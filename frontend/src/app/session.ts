import { createContext, useContext } from 'react'
import type { CurrentUser, Role } from '@/types'
export const landingPath = (role: Role) =>
  role === 'ADMIN' ? '/admin/users' : role === 'RESIDENT' ? '/me/apartment' : '/manage/buildings'
export const Session = createContext<CurrentUser | null>(null)
export function useUser() {
  const user = useContext(Session)
  if (!user) throw new Error('Thiếu phiên đăng nhập')
  return user
}
