// Ciclo del flete, paso 3: al aceptar se abre el chat; la cliente escribe y el fletero responde.
import fletes.Sesion
import fletes.Web
import internal.GlobalVariable

String pedido = GlobalVariable.solicitudDemo
String mensajes = "//ol[@aria-label='Mensajes']"
String pregunta = '¿Podés pasar después de las 17?'
String respuesta = 'Sí, paso 17:30.'

Sesion.ingresarComo('florencia')
Web.abrir('/chat')
Web.clic(Web.enlaceQueContiene('Carlos R.', pedido))
Web.escribirHastaHabilitar(Web.campo('Mensaje'), pregunta, Web.boton('Enviar'))
Web.clic(Web.boton('Enviar'))
Web.ver(mensajes + Web.texto(pregunta))

Sesion.cambiarA('carlos')
Web.abrir('/chat')
Web.clic(Web.enlaceQueContiene('Florencia L.', pedido))
Web.ver(mensajes + Web.texto(pregunta))
Web.escribirHastaHabilitar(Web.campo('Mensaje'), respuesta, Web.boton('Enviar'))
Web.clic(Web.boton('Enviar'))
Web.ver(mensajes + Web.texto(respuesta))

Sesion.cambiarA('florencia')
Web.abrir('/chat')
Web.clic(Web.enlaceQueContiene('Carlos R.', pedido))
Web.ver(mensajes + Web.texto(respuesta), 30)
Web.cerrar()
