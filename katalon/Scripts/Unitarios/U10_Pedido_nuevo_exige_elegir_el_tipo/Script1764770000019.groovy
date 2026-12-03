// El pedido nuevo no avanza sin elegir el tipo de flete, y avanza al elegirlo.
import fletes.Sesion
import fletes.Web

Sesion.ingresarComo('ana')
Web.abrir('/cliente/nuevo')
String error = Web.texto('Elegí qué tipo de flete es')
Web.clicHasta(Web.boton('Siguiente'), error)
Web.ver("//h2[normalize-space(.)='1. Tipo']")

Web.clic(Web.opcion('Mudanza'))
Web.ver("//h2[normalize-space(.)='2. Origen y destino']")
Web.noVer(error)
Web.cerrar()
