/** Sin backend: la sesión del panel responde de mentira y todo lo demás queda cortado. */
localStorage.setItem('renaser_panel_token', 'maqueta')
const permisos = ['ver_vacantes', 'ver_embudo', 'crear_sesiones_simulacion', 'editar_presentacion_empresa', 'ver_colaboradores']
const sesion = { usuarioId: 1, nombre: 'Lucía Paredes', correo: null, organizacionId: 1, empresa: 'Comercial Andina', permisos: permisos.map((codigo) => ({ codigo, alcance: 'TODO' })) }
const real = window.fetch.bind(window)
window.fetch = async (entrada, opciones) => {
  const url = String(entrada instanceof Request ? entrada.url : entrada)
  if (!url.includes('/api/')) return real(entrada, opciones)
  const cuerpo = url.endsWith('/sesion') ? sesion : null
  return new Response(JSON.stringify(cuerpo), { status: cuerpo ? 200 : 404, headers: { 'Content-Type': 'application/json' } })
}
