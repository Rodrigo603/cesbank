import { afterEach, describe, expect, it, vi } from 'vitest';
import { consultaDados, dadosApi } from './dados-cliente.api';

afterEach(() => vi.unstubAllGlobals());

describe('F006 — dados do cliente', () => {
  it('consulta somente os dados do cliente autenticado', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response(JSON.stringify({ cliente: 'cliente1' }), { status: 200 }));
    vi.stubGlobal('fetch', fetch);

    await consultaDados().queryFn!();

    expect(fetch.mock.calls[0]![0]).toContain('/backend/identidadeacesso/dados-cliente/me');
  });

  it('envia senha e confirmação pelos endpoints da sessão', async () => {
    const fetch = vi.fn()
      .mockResolvedValueOnce(new Response('{}', { status: 200 }))
      .mockResolvedValueOnce(new Response('{}', { status: 200 }));
    vi.stubGlobal('fetch', fetch);

    await dadosApi.senha({ senhaAtual: 'Senha123', novaSenha: 'NovaSenha123', canal: 'WEB' });
    await dadosApi.confirmar('123456');

    expect(fetch.mock.calls[0]![0]).toContain('/dados-cliente/me/senha');
    expect(fetch.mock.calls[1]![0]).toContain('/dados-cliente/me/contato/confirmacao');
    expect((fetch.mock.calls[1]![1] as RequestInit).body).toBe(JSON.stringify({ codigo: '123456' }));
  });
});
