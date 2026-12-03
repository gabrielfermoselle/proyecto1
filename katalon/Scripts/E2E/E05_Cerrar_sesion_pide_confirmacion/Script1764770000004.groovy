// Cerrar sesión pide confirmación: "Volver" deja todo como estaba y confirmar vuelve a pedir el login.
import fletes.Sesion
import fletes.Web

Sesion.ingresarComo('valeria')
String dialogo = Web.dialogo('¿Cerrar sesión?')

Web.clicHasta(Web.boton('Salir'), dialogo)
Web.clic(dialogo + Web.boton('Volver'))
Web.noVer(dialogo)
Web.esperarRuta('/cliente')

Web.clicHasta(Web.boton('Salir'), dialogo)
Web.clic(dialogo + Web.boton('Cerrar sesión'))
Web.esperarRuta('/login.*')
Web.abrir('/cliente')
Web.esperarRuta('/login.*')
Web.cerrar()
