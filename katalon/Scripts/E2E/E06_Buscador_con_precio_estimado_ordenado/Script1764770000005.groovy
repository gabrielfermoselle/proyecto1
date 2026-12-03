// Buscador de fleteros: con una solicitud de referencia muestra el precio estimado y ordena por precio.
import fletes.Sesion
import fletes.Web

Sesion.ingresarComo('ana')
Web.abrir('/cliente/fleteros')
Web.verTexto('cerca de')

Web.clic(Web.opcion('Una de mis solicitudes'))
Web.elegir(Web.campo('Ordenar por'), 'precio')
Web.clic(Web.boton('Buscar'))
Web.esperarRuta('.*ref=solicitud.*')
Web.verTexto('Estimado')

// Un monto por tarjeta: el precio estimado de cada fletero, de menor a mayor.
List montos = Web.js('''
	const lista = [...document.querySelectorAll('main ul')].find((ul) => ul.textContent.includes('Estimado'));
	return [...lista.children].map((li) => Number((li.querySelector('.tabular-nums')?.textContent ?? '').replace(/\\D/g, '')));
''')
assert montos.size() > 1
assert montos == montos.sort(false)
Web.cerrar()
