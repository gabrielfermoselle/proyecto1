// Un x-request-id válido que llega de un proxy se respeta; uno que podría ensuciar los logs se reemplaza.
import fletes.Http

String UUID = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/

assert Http.get('/login', ['x-request-id': 'proxy-abc-12345']).headers['x-request-id'] == 'proxy-abc-12345'
assert Http.get('/login', ['x-request-id': 'x" , "nivel": "falso']).headers['x-request-id'] ==~ UUID
