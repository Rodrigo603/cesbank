import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { clienteConsultas } from '../../../d5';
import { AcompanhamentoAberturaConta, loader } from './AcompanhamentoAberturaConta';

describe('Retomada da abertura', () => {
  afterEach(() => {
    clienteConsultas.clear();
    vi.unstubAllGlobals();
  });
  it('recupera a solicitação pela URL após recarregar a página sem reenviar documentos', async () => {
    const api = vi.fn(async () =>
      Response.json({
        identificador: '1',
        requisicao: 'req',
        nomeExibido: 'Lua',
        situacao: 'RECUSADA',
        decisao: { motivo: 'Documento incompatível', criterio: 'documentos' },
      }),
    );
    vi.stubGlobal('fetch', api);
    const roteador = createMemoryRouter(
      [{ path: '/:requisicao/acompanhamento', Component: AcompanhamentoAberturaConta, loader }],
      { initialEntries: ['/req/acompanhamento'] },
    );
    render(
      <QueryClientProvider client={clienteConsultas}>
        <RouterProvider router={roteador} />
      </QueryClientProvider>,
    );
    expect(await screen.findByRole('heading', { name: 'Cadastro recusado' })).toBeInTheDocument();
    expect(screen.getByText('Documento incompatível')).toBeInTheDocument();
    expect(api).toHaveBeenCalledWith(
      '/backend/cadastro/solicitacao-abertura-conta/req/acompanhamento',
      expect.objectContaining({ method: 'GET' }),
    );
    expect(
      screen.queryByRole('button', { name: 'Enviar cadastro para análise' }),
    ).not.toBeInTheDocument();
  });
});
