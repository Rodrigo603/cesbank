import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import userEvent from '@testing-library/user-event';
import { clienteConsultas } from '../../../d5';
import { ResultadoAberturaConta } from './ResultadoAberturaConta';

describe('Acompanhamento e acesso de F5', () => {
  afterEach(() => {
    clienteConsultas.clear();
    vi.unstubAllGlobals();
  });
  const base = { identificador: '1', requisicao: 'req', nomeExibido: 'Lua' };
  function mostrar(situacao: string) {
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <ResultadoAberturaConta resultado={{ ...base, situacao }} aoNovo={vi.fn()} />
        </MemoryRouter>
      </QueryClientProvider>,
    );
  }
  it('não anuncia aprovação nem oferece credenciais durante revisão', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => Response.json({ ...base, situacao: 'EM_ANALISE' })),
    );
    mostrar('EM_ANALISE');
    expect(
      screen.getByText('Cadastro recebido. Aguarde a revisão dos documentos pelo banco.'),
    ).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Criar acesso' })).not.toBeInTheDocument();
    await waitFor(() => expect(fetch).toHaveBeenCalled());
  });
  it('acompanha aprovação e cria acesso pela API, limpando a senha após sucesso', async () => {
    const api = vi.fn(async (_url: string, opcoes?: RequestInit) =>
      opcoes?.method === 'POST'
        ? new Response(null, { status: 200 })
        : Response.json({ ...base, situacao: 'CONTA_CONFIRMADA', conta: '42' }),
    );
    vi.stubGlobal('fetch', api);
    mostrar('EM_ANALISE');
    fireEvent.change(await screen.findByLabelText('Login'), { target: { value: 'cliente.lua' } });
    fireEvent.change(screen.getByLabelText('Senha'), { target: { value: 'Senha9Forte' } });
    await userEvent.click(screen.getByRole('button', { name: 'Criar acesso' }));
    expect(await screen.findByRole('status')).toHaveTextContent('Acesso criado');
    expect(screen.queryByLabelText('Senha')).not.toBeInTheDocument();
    expect(api).toHaveBeenCalledWith(
      '/backend/cadastro/solicitacao-abertura-conta/req/ativar-acesso',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ login: 'cliente.lua', senha: 'Senha9Forte' }),
      }),
    );
  });
});
