import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { api, ApiError } from '@/services/api'
import { useUser } from '@/app/session'
import { query } from '@/lib/format'
import type { Page } from '@/types'
export function useData<T>(path: string, enabled = true) {
  const user = useUser()
  return useQuery({
    queryKey: [user.id, path],
    queryFn: ({ signal }) => api<T>(path, { signal }),
    enabled,
  })
}
export function useAll<T>(path: string, enabled = true) {
  const user = useUser()
  return useQuery({
    queryKey: [user.id, path, 'all'],
    enabled,
    queryFn: async ({ signal }) => {
      const items: T[] = []
      for (let page = 0; ; page++) {
        const batch = await api<Page<T>>(query(path, { page, size: 100 }), { signal })
        items.push(...batch.items)
        if (page + 1 >= batch.totalPages) return items
      }
    },
  })
}
export function useSave<T = unknown>(done?: (result: T) => void) {
  const client = useQueryClient()
  const user = useUser()
  return useMutation({
    mutationFn: ({
      path,
      body,
      method = 'POST',
    }: {
      path: string
      body?: unknown
      method?: 'POST' | 'PUT' | 'PATCH' | 'DELETE'
    }) => api<T>(path, { method, body }),
    onSuccess: (value) => {
      void client.invalidateQueries({ queryKey: [user.id] })
      done?.(value)
    },
    onError: (error) => {
      if (error instanceof ApiError && error.status === 409) {
        void client.invalidateQueries({ queryKey: [user.id] })
      }
    },
  })
}
