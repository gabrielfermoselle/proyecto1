// Ciclo del flete, paso 1: Carlos (fletero) ve el pedido de Florencia cerca suyo y presupuesta.
// Los pasos 1 a 4 van en orden y necesitan la base recién cargada con el seed de demo.
import fletes.Sesion
import fletes.Web
import internal.GlobalVariable

String pedido = GlobalVariable.solicitudDemo

Sesion.ingresarComo('carlos')
Web.abrir('/fletero')
Web.clic(Web.enlace(pedido))
Web.verTitulo(pedido)
// La dirección exacta no se muestra hasta que acepten el presupuesto.
Web.verTexto('La dirección exacta y el teléfono aparecen si el cliente acepta tu presupuesto.')

Web.escribir(Web.campo('Tu precio ($)'), '23500')
Web.escribir(Web.campo('Descripción del presupuesto (opcional)'), 'Llevo la bici parada y atada.')
// El texto del botón incluye el monto: si ya dice 23.500, la página está hidratada.
Web.clic(Web.botonQueEmpieza('Enviar presupuesto de') + "[contains(., '23.500')]")
Web.recargarHastaVer("//*[self::h2 or self::h3][normalize-space(.)='Tu presupuesto']")

Web.abrir('/fletero/trabajos?tab=presupuestos')
Web.verTexto(pedido)
Web.cerrar()
