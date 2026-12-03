// Ciclo del flete, paso 2: Florencia recibe el presupuesto (todavía sin chat), lo acepta y se crea el flete para los dos.
import fletes.Sesion
import fletes.Web
import internal.GlobalVariable

String pedido = GlobalVariable.solicitudDemo
String recibidos = "//section[@aria-labelledby='titulo-presupuestos']"

Sesion.ingresarComo('florencia')
Web.abrir('/cliente')
Web.clic(Web.enlaceQueContiene(pedido))
Web.ver(recibidos + Web.texto('Carlos R.'))
Web.ver(recibidos + Web.texto('23.500'))
Web.ver(recibidos + Web.texto('Llevo la bici parada y atada.'))
// El chat se abre recién cuando acepta.
Web.noVer(recibidos + Web.enlace('Chat'))

String dialogo = Web.dialogo('¿Aceptar este presupuesto?')
Web.clicHasta(recibidos + Web.botonQueEmpieza('Aceptar'), dialogo)
Web.ver(dialogo + Web.texto('Carlos R.'))
Web.clic(dialogo + Web.boton('Aceptar y confirmar'))
Web.noVer(dialogo, 20)
Web.esperarRuta('/cliente/pedido/.*')
Web.recargarHastaVer(Web.texto('Etapa 1 de 7: Confirmado'))

// El fletero ve el flete confirmado y, ahora sí, cómo llegar a la dirección exacta.
Sesion.cambiarA('carlos')
Web.abrir('/fletero/trabajos')
Web.clic("//*[@id='contenido']" + Web.enlace(pedido))
Web.esperarRuta('/fletero/pedido/.*')
Web.verTexto('Etapa 1 de 7: Confirmado')
Web.ver(Web.enlace('Cómo llegar'))
Web.cerrar()
