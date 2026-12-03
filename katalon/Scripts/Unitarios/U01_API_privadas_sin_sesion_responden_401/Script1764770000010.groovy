// Las API privadas responden 401 sin sesión, con un mensaje claro y sin guardarse en caché.
import fletes.Http

for (String ruta : ['/api/notificaciones', '/api/chat/bandeja', '/api/fletes/cualquiera/comprobante']) {
	Map r = Http.get(ruta)
	assert r.estado == 401 : ruta
	assert Http.json(r).error == 'Tu sesión expiró.' : ruta
	assert r.headers['cache-control']?.contains('no-store') : ruta
}
