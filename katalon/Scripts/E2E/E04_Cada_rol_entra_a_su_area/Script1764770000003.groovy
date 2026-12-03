// Cliente, fletero y admin: /panel lleva a su área y las áreas de otros roles lo devuelven a la suya.
import fletes.Sesion
import fletes.Web

List casos = [
	[cuenta: 'ana', inicio: '/cliente', titulo: 'Mis pedidos', ajenas: ['/fletero', '/admin']],
	[cuenta: 'carlos', inicio: '/fletero', titulo: 'Pedidos disponibles', ajenas: ['/cliente', '/admin']],
	[cuenta: 'admin', inicio: '/admin/fleteros', titulo: 'Fleteros', ajenas: ['/cliente', '/fletero', '/chat']],
]

for (Map c : casos) {
	Sesion.cambiarA(c.cuenta)
	Web.abrir('/panel')
	Web.esperarRuta(c.inicio)
	Web.verTitulo(c.titulo)
	for (String ajena : c.ajenas) {
		Web.abrir(ajena)
		Web.esperarRuta(c.inicio)
	}
	// "Mi cuenta" es común a todos los roles.
	Web.abrir('/perfil')
	Web.verTitulo('Mi cuenta')
}
Web.cerrar()
