// Sin sesión, un área privada redirige al login (307) recordando a dónde se quería ir.
import fletes.Http

Map r = Http.get('/admin')
assert r.estado == 307
assert r.headers['location'].contains('/login?callbackUrl=%2Fadmin')
