import { CodeSearch, matchesCode } from './FinanceList'
import { useState, type ReactNode } from 'react'
import { useData, useAll } from '@/hooks/data'
import { query } from '@/lib/format'
import { Pager, Result, ErrorText, Empty } from './ui'
import { options } from './Forms'
import type { Apartment, Building, Page } from '@/types'

function normalizeSearch(value: string) {
  return value
    .toLowerCase()
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .replaceAll('đ', 'd')
    .trim()
    .replace(/\s+/g, ' ')
}

export function SearchableCollection<T>({
  path,
  params = {},
  placeholder,
  fields,
  filters,
  children,
}: {
  path: string
  params?: Record<string, string>
  placeholder: string
  fields: (item: T) => (string | null | undefined)[]
  filters?: ReactNode
  children: (rows: T[]) => ReactNode
}) {
  const [search, setSearch] = useState('')
  const term = normalizeSearch(search)
  const url = query(path, params)
  const list = useAll<T>(url, !!term)
  return (
    <>
      <div className="toolbar">
        <div className="filters w-full">
          {filters}
          <input
            type="search"
            aria-label={placeholder}
            placeholder={placeholder}
            className="control flex-1 min-w-0 sm:min-w-72"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>
      {!term ? (
        <Collection<T> path={path} params={params}>
          {children}
        </Collection>
      ) : (
        <Result value={list}>
          {(items) => (
            <SearchResults
              key={JSON.stringify([url, term])}
              rows={items.filter((item) =>
                fields(item).some((field) => field && normalizeSearch(field).includes(term)),
              )}
            >
              {children}
            </SearchResults>
          )}
        </Result>
      )}
    </>
  )
}
function SearchResults<T>({ rows, children }: { rows: T[]; children: (rows: T[]) => ReactNode }) {
  const [index, go] = useState(0)
  if (!rows.length) return <Empty>Không tìm thấy kết quả phù hợp.</Empty>
  const size = 10,
    totalPages = Math.ceil(rows.length / size),
    page = Math.min(index, totalPages - 1)
  const items = rows.slice(page * size, (page + 1) * size)
  return (
    <>
      {children(items)}
      <Pager data={{ page, size, totalPages, totalElements: rows.length, items }} onPage={go} />
    </>
  )
}

export function Collection<T>({
  path,
  params = {},
  children,
}: {
  path: string
  params?: Record<string, string>
  children: (items: T[]) => ReactNode
}) {
  return (
    <Paged key={query(path, params)} path={path} params={params}>
      {children}
    </Paged>
  )
}
function Paged<T>({
  path,
  params,
  children,
}: {
  path: string
  params: Record<string, string>
  children: (items: T[]) => ReactNode
}) {
  const [page, go] = useState(0)
  const list = useData<Page<T>>(query(path, { ...params, page, size: 10 }))
  return (
    <Result value={list}>
      {(result) => (
        <>
          {children(result.items)}
          <Pager data={result} onPage={go} />
        </>
      )}
    </Result>
  )
}
export function Select({
  label,
  choices,
  value,
  change,
}: {
  label: string
  choices: (string | [string, string])[]
  value: string
  change: (v: string) => void
}) {
  return (
    <select
      aria-label={label}
      className="control"
      value={value}
      onChange={(e) => change(e.target.value)}
    >
      <option value="">{label}</option>
      {options(choices)}
    </select>
  )
}
export const aptOptions = (rows: Apartment[] = []): [string, string][] =>
  rows.map((a) => [a.id, a.buildingName + ' · ' + a.apartmentNumber])
export function HousingFilter({
  search,
  onSearch,
  value,
  change,
}: {
  search?: string
  onSearch?: (s: string) => void
  value: { buildingId: string; apartmentId: string }
  change: (v: typeof value) => void
}) {
  const buildings = useAll<Building>('/buildings')
  const units = useAll<Apartment>('/apartments')
  return (
    <>
      <Select
        label="Tất cả tòa nhà"
        value={value.buildingId}
        choices={buildings.data?.map((b) => [b.id, b.name]) ?? []}
        change={(buildingId) => {
          onSearch?.('')
          change({ buildingId, apartmentId: '' })
        }}
      />
      {onSearch && (
        <CodeSearch
          value={search ?? ''}
          change={(s) => {
            onSearch(s)
            const exact = units.data?.filter(
              (a) =>
                (!value.buildingId || value.buildingId === a.buildingId) &&
                a.apartmentNumber.toLowerCase() === s.trim().toLowerCase(),
            )
            change({ ...value, apartmentId: exact?.length === 1 ? exact[0].id : '' })
          }}
        />
      )}
      <Select
        label={search?.trim() ? 'Chọn căn hộ' : 'Tất cả căn hộ'}
        value={value.apartmentId}
        choices={aptOptions(
          units.data?.filter(
            (a) =>
              (!value.buildingId || value.buildingId === a.buildingId) &&
              matchesCode(a.apartmentNumber, search ?? ''),
          ),
        )}
        change={(apartmentId) => change({ ...value, apartmentId })}
      />
      <ErrorText error={buildings.error || units.error} />
    </>
  )
}
