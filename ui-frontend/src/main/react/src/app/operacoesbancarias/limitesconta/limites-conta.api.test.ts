import { afterEach, describe, expect, it, vi } from 'vitest';
import { consultaHistorico, limitesApi } from './limites-conta.api';

afterEach(() => vi.unstubAllGlobals());

describe('F007 — limites da conta', () => {
  it('consulta o histórico paginado da conta', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('[]', { status: 200 }));
    vi.stubGlobal('fetch', fetch);

    await consultaHistorico('0001/1000000001', 1, 10).queryFn!({} as never);

    expect(fetch.mock.calls[0]![0]).toContain('/limites-conta/0001%2F1000000001/historico?indicePagina=1&tamanhoPagina=10');
  });

  it('envia a solicitação de limites sem identidade no payload', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('{}', { status: 200 }));
    vi.stubGlobal('fetch', fetch);

    await limitesApi.solicitar('0001/1000000001', {
      diario: { valor: '1000.00', moeda: 'BRL' },
      porTransacao: { valor: '500.00', moeda: 'BRL' },
      noturno: { valor: '200.00', moeda: 'BRL' },
      saque: { valor: '300.00', moeda: 'BRL' },
    });

    const corpo = JSON.parse((fetch.mock.calls[0]![1] as RequestInit).body as string);
    expect(corpo).not.toHaveProperty('cliente');
    expect(corpo).not.toHaveProperty('conta');
    expect(corpo.diario).toEqual({ valor: '1000.00', moeda: 'BRL' });
  });
});
