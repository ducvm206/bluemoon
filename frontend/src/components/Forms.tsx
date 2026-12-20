import { useId, type ReactNode, type FormEvent } from 'react'
import { ApiError } from '@/services/api'
import { Button, ErrorText, Modal, PasswordInput } from './ui'
import { labels } from '@/lib/format'
import { useSave } from '@/hooks/data'
import { LoaderCircle } from 'lucide-react'

type Option = string | [string, string]
export function options(values: Option[]) {
  return values.map((item) => {
    const [key, label] = typeof item === 'string' ? [item, labels[item] ?? item] : item
    return (
      <option value={key} key={key}>
        {label}
      </option>
    )
  })
}
type FieldProps = {
  name: string
  label: string
  value?: string | number | null
  type?: string
  choices?: Option[]
  optional?: boolean
  wide?: boolean
  min?: string | number
  max?: string | number
  step?: number
  limit?: number
  placeholder?: string
  onChange?: (value: string) => void
  auto?: string
}
export function Field({
  name,
  label,
  value,
  type = 'text',
  choices,
  optional,
  wide,
  min,
  max,
  step,
  limit,
  placeholder,
  onChange,
  auto,
}: FieldProps) {
  const id = useId()
  const shared = {
    name,
    id,
    required: !optional,
    defaultValue: value ?? '',
    className: 'control',
    onChange: (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) =>
      onChange?.(e.target.value),
  }
  return (
    <div className={wide ? 'col-span-full' : ''}>
      <label htmlFor={id}>
        {label}
        {!optional && (
          <span aria-hidden="true" className="text-red-600">
            {' '}
            *
          </span>
        )}
      </label>
      {choices ? (
        <select {...shared}>
          <option value="">{placeholder ?? 'Chọn…'}</option>
          {options(choices)}
        </select>
      ) : type === 'textarea' ? (
        <textarea rows={3} {...shared} maxLength={limit} />
      ) : type === 'password' ? (
        <PasswordInput
          {...shared}
          label={label}
          minLength={name === 'currentPassword' ? 1 : 8}
          maxLength={128}
          autoComplete={auto ?? 'new-password'}
        />
      ) : (
        <input
          {...shared}
          autoComplete={auto}
          type={type}
          maxLength={limit}
          min={min}
          max={max}
          step={step}
          placeholder={placeholder}
        />
      )}
    </div>
  )
}
export function valuesOf(form: HTMLFormElement) {
  const values: Record<string, string | number | null | boolean> = {}
  for (const [name, raw] of new FormData(form)) {
    const node = form.elements.namedItem(name)
    if (typeof raw !== 'string') continue
    const value = /password$/i.test(name) ? raw : raw.trim()
    values[name] =
      value === ''
        ? null
        : node instanceof HTMLInputElement && node.type === 'number'
          ? Number(value)
          : value
  }
  for (const node of form.querySelectorAll<HTMLInputElement>('input[type=checkbox]'))
    values[node.name] = node.checked
  return values
}
export function SaveForm<T = unknown>({
  title,
  children,
  path,
  method,
  transform,
  onClose,
  onSuccess,
  disabled = false,
  submit = 'Lưu thay đổi',
}: {
  title: string
  children: ReactNode
  path: string
  method?: 'PUT' | 'PATCH' | 'DELETE' | 'POST'
  transform?: (data: ReturnType<typeof valuesOf>) => unknown
  onClose: () => void
  onSuccess?: (value: T) => void
  submit?: string
  disabled?: boolean
}) {
  const save = useSave<T>((value) => {
    onClose()
    onSuccess?.(value)
  })
  function send(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (disabled || save.isPending) return
    const values = valuesOf(e.currentTarget)
    save.mutate({
      path,
      method,
      body: method === 'DELETE' ? undefined : transform ? transform(values) : values,
    })
  }
  return (
    <Modal
      title={title}
      onClose={() => {
        if (!save.isPending) onClose()
      }}
    >
      <form className="grid-form" onSubmit={send}>
        {children}
        <div className="col-span-full">
          <ErrorText error={save.error} />
          {save.error instanceof ApiError &&
            Object.entries(save.error.details).map(([name, msg]) => (
              <p className="text-sm text-red-700" key={name}>
                {name} – {msg}
              </p>
            ))}
        </div>
        <div className="flex gap-3 justify-end col-span-full">
          <Button variant="outline" disabled={save.isPending} onClick={onClose}>
            Hủy
          </Button>
          <Button
            type="submit"
            disabled={disabled || save.isPending}
            variant={method === 'DELETE' ? 'danger' : 'default'}
          >
            {save.isPending && <LoaderCircle className="animate-spin" />}
            {submit}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
