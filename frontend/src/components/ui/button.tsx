import type { ComponentProps } from 'react'
import { Slot } from '@radix-ui/react-slot'
import { cva, type VariantProps } from 'class-variance-authority'
import { twMerge } from 'tailwind-merge'
const styles = cva(
  'inline-flex items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-sm font-bold transition-colors disabled:opacity-55 disabled:cursor-not-allowed [&_svg]:shrink-0 [&_svg]:size-[18px]',
  {
    variants: {
      variant: {
        default: 'bg-primary text-white hover:bg-blue-800 shadow-sm',
        outline: 'border border-line bg-white text-ink hover:bg-slate-50',
        ghost: 'text-muted hover:text-primary hover:bg-blue-50',
        danger: 'bg-red-600 text-white hover:bg-red-700',
      },
    },
    defaultVariants: { variant: 'default' },
  },
)
export function Button({
  className,
  asChild,
  variant,
  type = 'button',
  ...props
}: ComponentProps<'button'> & VariantProps<typeof styles> & { asChild?: boolean }) {
  const Comp = asChild ? Slot : 'button'
  return (
    <Comp
      {...props}
      type={asChild ? undefined : type}
      className={twMerge(styles({ variant }), className)}
    />
  )
}
