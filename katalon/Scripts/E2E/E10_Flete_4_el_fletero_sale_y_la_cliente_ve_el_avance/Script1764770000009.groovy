// Ciclo del flete, paso 4: el fletero sale a buscar la carga (con confirmación) y la cliente ve la nueva etapa.
import fletes.Sesion
import fletes.Web
import internal.GlobalVariable

String pedido = GlobalVariable.solicitudDemo
String accion = 'Salgo a buscar la carga'
String dialogo = Web.dialogo(accion)

Sesion.ingresarComo('carlos')
Web.abrir('/fletero/trabajos')
Web.clic("//*[@id='contenido']" + Web.enlace(pedido))
Web.esperarRuta('/fletero/pedido/.*')
Web.clicHasta("//*[@id='contenido']" + Web.boton(accion), dialogo)
Web.clic(dialogo + Web.boton('Sí, confirmar'))
Web.noVer(dialogo, 25)
Web.recargarHastaVer(Web.texto('Etapa 2 de 7: En camino al origen'))

Sesion.cambiarA('florencia')
Web.abrir('/cliente')
Web.clic(Web.enlaceQueContiene(pedido))
Web.verTexto('Etapa 2 de 7: En camino al origen')
Web.cerrar()
