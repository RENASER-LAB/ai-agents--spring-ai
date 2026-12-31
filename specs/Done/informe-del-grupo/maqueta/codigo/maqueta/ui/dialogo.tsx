import * as React from 'react'
import { Dialog as D, DropdownMenu as M } from 'radix-ui'
import { cn } from '@/ui/shadcn/utils'
import { IconoCruz } from '@/ui/Iconos'

/** Diálogo y menú de shadcn, con los colores del panel. En el proyecto todavía no están. */
export const Dialog = D.Root
export const DialogClose = D.Close
export const DialogTitle = D.Title
export const DialogDescription = D.Description

export function DialogContent({ className, children, ...props }: React.ComponentProps<typeof D.Content>) {
  return (
    <D.Portal>
      <D.Overlay className="fixed inset-0 z-50 bg-black/40 data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=open]:animate-in data-[state=open]:fade-in-0" />
      <D.Content
        data-slot="dialog-content"
        className={cn(
          'fixed top-1/2 left-1/2 z-50 flex max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-xl -translate-x-1/2 -translate-y-1/2 flex-col rounded-lg border bg-card text-foreground shadow-xl outline-none duration-200 data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=closed]:zoom-out-95 data-[state=open]:animate-in data-[state=open]:fade-in-0 data-[state=open]:zoom-in-95',
          className,
        )}
        {...props}
      >
        {children}
        <D.Close data-slot="button" className="absolute top-3 right-3 grid size-11 place-items-center rounded-md text-muted-foreground hover:bg-black/5" aria-label="Cerrar">
          <IconoCruz tamano={18} />
        </D.Close>
      </D.Content>
    </D.Portal>
  )
}

export const DropdownMenu = M.Root
export const DropdownMenuTrigger = M.Trigger

export function DropdownMenuContent({ className, ...props }: React.ComponentProps<typeof M.Content>) {
  return (
    <M.Portal>
      <M.Content
        data-slot="dropdown-menu-content"
        align="end"
        sideOffset={6}
        className={cn(
          'z-50 w-80 max-w-[calc(100vw-2rem)] origin-(--radix-dropdown-menu-content-transform-origin) rounded-md border bg-popover p-1 text-popover-foreground shadow-lg data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=closed]:zoom-out-95 data-[state=open]:animate-in data-[state=open]:fade-in-0 data-[state=open]:zoom-in-95',
          className,
        )}
        {...props}
      />
    </M.Portal>
  )
}

export function DropdownMenuItem({ className, ...props }: React.ComponentProps<typeof M.Item>) {
  return (
    <M.Item
      data-slot="dropdown-menu-item"
      className={cn('flex cursor-pointer flex-col gap-0.5 rounded-sm px-3 py-2.5 text-sm outline-none select-none focus:bg-accent', className)}
      {...props}
    />
  )
}
