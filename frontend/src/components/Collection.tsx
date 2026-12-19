import { useState, type ReactNode } from 'react'
import { useData, useAll } from '@/hooks/data'
import { query } from '@/lib/format'
import { Pager, Result, ErrorText } from './ui'
import { options } from './Forms'
import type { Apartment, Building, Page } from '@/types'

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
  value,
  change,
}: {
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
        change={(buildingId) => change({ buildingId, apartmentId: '' })}
      />
      <Select
        label="Tất cả căn hộ"
        value={value.apartmentId}
        choices={aptOptions(
          units.data?.filter((a) => !value.buildingId || value.buildingId === a.buildingId),
        )}
        change={(apartmentId) => change({ ...value, apartmentId })}
      />
      <ErrorText error={buildings.error || units.error} />
    </>
  )
}
