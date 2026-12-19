import { useState, type ReactNode, type ComponentProps } from 'react'
import * as Dialog from '@radix-ui/react-dialog'
import {
  AlertCircle,
  ChevronLeft,
  ChevronRight,
  Eye,
  EyeOff,
  Inbox,
  LoaderCircle,
  X,
} from 'lucide-react'
import { Button } from './ui/button'
import { labels } from '@/lib/format'
import type { Page } from '@/types'
export { Button }
export function Brand() {
  return (
    <div className="brand">
      <svg width="43" height="43" viewBox="0 0 44 44" fill="currentColor" aria-hidden="true">
        <path d="M23 3A19 19 0 1 0 41 26C26 37 8 17 23 3Z" />
        <path d="M29 5Q30 13 37 14Q30 15 29 23Q28 15 21 14Q28 13 29 5Z" fill="#ffc569" />
        <circle cx="38" cy="5" r="1.8" />
      </svg>
      Blue Moon
    </div>
  )
}
export function Modal({
  title,
  children,
  onClose,
}: {
  title: string
  children: ReactNode
  onClose: () => void
}) {
  return (
    <Dialog.Root
      open
      onOpenChange={(o) => {
        if (!o) onClose()
      }}
    >
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 bg-slate-950/45 z-40 backdrop-blur-[2px]" />
        <Dialog.Content
          aria-describedby={undefined}
          className="fixed z-50 top-1/2 left-1/2 -translate-1/2 bg-white rounded-2xl shadow-2xl w-[min(94vw,520px)] max-h-[92dvh] overflow-auto p-6"
        >
          <div className="flex items-center justify-between mb-5 gap-4">
            <Dialog.Title className="text-xl font-extrabold">{title}</Dialog.Title>
            <Dialog.Close className="p-1 text-muted" aria-label="Đóng">
              <X size={21} />
            </Dialog.Close>
          </div>
          {children}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
export function PasswordInput({ label, ...props }: ComponentProps<'input'> & { label: string }) {
  const [show, toggle] = useState(false)
  return (
    <div className="relative">
      <input {...props} type={show ? 'text' : 'password'} className="control pr-12" />
      <button
        className="absolute inset-y-0 right-0 px-4 text-muted"
        type="button"
        title={(show ? 'Ẩn ' : 'Hiện ') + label}
        onClick={() => toggle(!show)}
      >
        {show ? <EyeOff size={19} /> : <Eye size={19} />}
      </button>
    </div>
  )
}
export function ErrorText({ error }: { error?: unknown }) {
  if (!error) return null
  return (
    <div
      role="alert"
      className="text-sm flex items-start gap-2 rounded-xl bg-rose-50 text-red-800 p-3"
    >
      <AlertCircle size={18} className="shrink-0 mt-0.5" />
      {error instanceof Error ? error.message : String(error)}
    </div>
  )
}
export function Loading() {
  return (
    <div role="status" className="flex gap-3 items-center justify-center text-muted py-12">
      <LoaderCircle className="animate-spin" size={20} />
      Đang tải…
    </div>
  )
}
export function Result<T>({
  value,
  children,
}: {
  value: { data?: T; error: Error | null; refetch: () => unknown }
  children: (data: T) => ReactNode
}) {
  if (value.error)
    return (
      <div className="space-y-3">
        <ErrorText error={value.error} />
        <Button variant="outline" onClick={() => value.refetch()}>
          Thử lại
        </Button>
      </div>
    )
  return value.data === undefined ? <Loading /> : <>{children(value.data)}</>
}
export function Empty({ children = 'Chưa có dữ liệu' }: { children?: ReactNode }) {
  return (
    <div className="flex items-center flex-col gap-2 py-10 px-4 text-center text-muted text-sm">
      <Inbox size={28} strokeWidth={1.5} />
      {children}
    </div>
  )
}
export function Badge({ status }: { status: string }) {
  const color = ['ACTIVE', 'OCCUPIED', 'RESOLVED'].includes(status)
    ? 'bg-emerald-50 text-emerald-800'
    : ['LOCKED', 'REJECTED'].includes(status)
      ? 'bg-red-50 text-red-700'
      : ['PENDING', 'MAINTENANCE'].includes(status)
        ? 'bg-amber-50 text-amber-900'
        : 'bg-blue-50 text-blue-800'
  return (
    <span className={'rounded-full px-2.5 py-1 text-xs font-bold whitespace-nowrap ' + color}>
      {labels[status] ?? status}
    </span>
  )
}
export function Table({
  heads,
  children,
  empty,
}: {
  heads: string[]
  children: ReactNode
  empty?: boolean
}) {
  return empty ? (
    <Empty />
  ) : (
    <div className="overflow-x-auto">
      <table>
        <thead>
          <tr>
            {heads.map((h) => (
              <th key={h}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  )
}
export function Pager({ data, onPage }: { data: Page<unknown>; onPage: (n: number) => void }) {
  return (
    <div className="flex gap-2 border-t border-line items-center px-5 py-3 text-xs text-muted">
      <span className="mr-auto">{data.totalElements} kết quả</span>
      <Button
        aria-label="Trang trước"
        variant="outline"
        className="p-1.5"
        disabled={!data.page}
        onClick={() => onPage(data.page - 1)}
      >
        <ChevronLeft />
      </Button>
      {data.page + 1} / {Math.max(1, data.totalPages)}
      <Button
        aria-label="Trang sau"
        variant="outline"
        className="p-1.5"
        disabled={data.page + 1 >= data.totalPages}
        onClick={() => onPage(data.page + 1)}
      >
        <ChevronRight />
      </Button>
    </div>
  )
}
export function Title({
  name,
  desc,
  children,
}: {
  name: string
  desc?: string
  children?: ReactNode
}) {
  return (
    <div className="flex flex-wrap justify-between gap-3 items-center">
      <div>
        <h1 className="font-extrabold text-[clamp(1.45rem,3vw,1.85rem)] tracking-tight">{name}</h1>
        {desc && <p className="text-muted mt-1">{desc}</p>}
      </div>
      {children}
    </div>
  )
}
