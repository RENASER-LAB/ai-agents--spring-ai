import type { ReactNode } from 'react'

/** Un enlace a otra hoja del PDF. En pantalla desplaza; en el PDF exportado salta a la hoja. */
export function Ir({ a, className, actual, children }: { a: string; className?: string; actual?: boolean; children: ReactNode }) {
  return (
    <a className={className} href={`#${a}`} aria-current={actual ? 'page' : undefined}
      onClick={(ev) => { ev.preventDefault(); document.getElementById(a)?.scrollIntoView({ behavior: 'smooth' }) }}>{children}</a>
  )
}
