import { chamarApi, retomarOperacaoConjunta, possuiOperacaoConjunta } from './api';
import { clienteConsultas, chaveAutenticacao } from './cliente-consultas';

afterEach(() => {
  vi.unstubAllGlobals();
  clienteConsultas.clear();
  sessionStorage.clear();
});

it('retoma o mesmo corpo e identificador somente na sessão do solicitante', async () => {
  clienteConsultas.setQueryData(chaveAutenticacao, { usuario: 'maria' });
  const simulado = vi
    .fn()
    .mockResolvedValueOnce(
      Response.json(
        { codigo: 'DebitoConjuntoPendente', aprovacao: 'ap1', mensagem: 'Aguarde' },
        { status: 428 },
      ),
    )
    .mockResolvedValueOnce(Response.json({ situacao: 'EFETIVADA' }));
  vi.stubGlobal('fetch', simulado);
  const corpo = { conta: '1', valor: '10.00', destino: '2' };
  await expect(chamarApi('/backend/transferir', { method: 'POST', corpo })).rejects.toThrow();
  expect(possuiOperacaoConjunta('ap1')).toBe(true);
  clienteConsultas.setQueryData(chaveAutenticacao, { usuario: 'terceiro' });
  expect(possuiOperacaoConjunta('ap1')).toBe(false);
  await expect(retomarOperacaoConjunta('ap1')).rejects.toThrow();
  expect(simulado).toHaveBeenCalledTimes(1);
  clienteConsultas.setQueryData(chaveAutenticacao, { usuario: 'maria' });
  await expect(retomarOperacaoConjunta('ap1')).resolves.toEqual({ situacao: 'EFETIVADA' });
  expect(simulado.mock.calls[1][1].body).toBe(JSON.stringify(corpo));
  expect(simulado.mock.calls[1][1].headers['X-Operacao-Conjunta']).toBe(
    simulado.mock.calls[0][1].headers['X-Operacao-Conjunta'],
  );
  expect(possuiOperacaoConjunta('ap1')).toBe(false);
});
