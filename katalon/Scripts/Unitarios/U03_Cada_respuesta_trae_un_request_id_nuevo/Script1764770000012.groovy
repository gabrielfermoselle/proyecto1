// Páginas y API devuelven un x-request-id (UUID) distinto en cada respuesta, para rastrear los logs.
import fletes.Http

String UUID = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/
String pagina = Http.get('/login').headers['x-request-id']
String api = Http.get('/api/notificaciones').headers['x-request-id']

assert pagina ==~ UUID
assert api ==~ UUID
assert pagina != api
