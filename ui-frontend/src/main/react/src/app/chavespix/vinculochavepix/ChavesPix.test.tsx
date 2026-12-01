import { afterEach, describe, expect, it, vi } from 'vitest';
import { chavesApi, valorMascarado } from './chaves-pix.api';

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('F001 — Chaves Pix', () => {
  it('envia cadastro com requestId, conta, chave e motivo sem identidade do navegador', async () => {
    const fetch = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          situacao: 'CONCLUIDA',
          vinculo: '17',
          resultado: 'PENDENTE_CONFIRMACAO',
        }),
        { status: 200 },
      ),
    );
    vi.stubGlobal('fetch', fetch);
    await chavesApi.cadastrar({
      requestId: '6c6496e7-d78f-4f66-87d1-fbfc7a508c1d',
      conta: 'conta1',
      tipo: 'EMAIL',
      valor: 'cliente@cesbank.com',
      motivo: 'SOLICITADO_PELO_USUARIO',
    });
    const opcoes = fetch.mock.calls[0]![1] as RequestInit;
    const corpo = JSON.parse(opcoes.body as string) as Record<string, unknown>;
    expect(fetch.mock.calls[0]![0]).toContain('/cadastrar');
    expect(opcoes.method).toBe('POST');
    expect(corpo).toMatchObject({
      requestId: '6c6496e7-d78f-4f66-87d1-fbfc7a508c1d',
      conta: 'conta1',
      tipo: 'EMAIL',
      valor: 'cliente@cesbank.com',
      motivo: 'SOLICITADO_PELO_USUARIO',
    });
    expect(corpo).not.toHaveProperty('cliente');
    expect(corpo).not.toHaveProperty('situacao');
  });

  it('exclui com requestId e motivo explícitos', async () => {
    const fetch = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ situacao: 'CONCLUIDA', vinculo: '17', resultado: 'EXCLUIDA' }), {
        status: 200,
      }),
    );
    vi.stubGlobal('fetch', fetch);
    await chavesApi.excluir('17', '351f6e5f-3384-43c5-9568-7c822b3dd77a', 'FRAUDE_OU_SUSPEITA');
    const corpo = JSON.parse((fetch.mock.calls[0]![1] as RequestInit).body as string);
    expect(corpo).toEqual({
      requestId: '351f6e5f-3384-43c5-9568-7c822b3dd77a',
      motivo: 'FRAUDE_OU_SUSPEITA',
    });
  });

  it('mascara documentos próprios exibidos e preserva os demais tipos de chave', () => {
    expect(valorMascarado('CPF', '52998224725')).toBe('*********25');
    expect(valorMascarado('CNPJ', '00000000000191')).toBe('************91');
    expect(valorMascarado('EMAIL', 'cliente@cesbank.com')).toBe('cliente@cesbank.com');
  });
});