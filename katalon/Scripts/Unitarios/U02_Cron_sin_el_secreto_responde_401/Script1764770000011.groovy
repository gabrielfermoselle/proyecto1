// El mantenimiento diario (cron) rechaza a quien no trae el secreto.
import fletes.Http

assert Http.get('/api/cron/mantenimiento').estado == 401

Map conOtro = Http.get('/api/cron/mantenimiento', [authorization: 'Bearer cualquier-cosa'])
assert conOtro.estado == 401
assert Http.json(conOtro).error == 'No autorizado.'
