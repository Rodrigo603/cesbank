import { QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, Outlet } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { clienteConsultas } from '../../d5/cliente-consultas';
import { NotificacoesProvider } from '../../d5/NotificacoesProvider';
import './Boletos';
import './InterposicaoRecurso';
import { rotasBoleto } from './rotas-boleto';

const identificador = '9e7c0d9f-a378-40de-bac8-c75f17510026';
const codigo = '00197164700000100000500940144816060680935031';
const previa = {
  dataLiquidacao: '2026-12-01',
  nominal: '100.00',
  multa: '0.00',
  juros: '0.00',
  desconto: '0.00',
  total: '100.00',
};

function ContextoDeTeste() {
  return (
    <NotificacoesProvider>
      <Outlet />
    </NotificacoesProvider>
  );
}

describe('Boletos', () => {
  afterEach(() => {
    clienteConsultas.clear();
    vi.unstubAllGlobals();
  });

  it('aceita a busca por código e envia a prévia na confirmação', async () => {
    const requisicoes = vi.fn(async (entrada: RequestInfo | URL, _opcoes?: RequestInit) => {
      const url = new URL(String(entrada), 'https://cesbank.test');
      if (url.pathname.endsWith('/conta-bancaria/pesquisa')) {
        return Response.json({ resultado: { projecoes: [
          { identificador: 'conta-1', agencia: '0001', numero: '1000000001', ativa: true, moeda: 'BRL' },
        ], total: 1 } });
      }
      if (url.pathname.endsWith('/conta-bancaria/tetos')) {
        return Response.json({ diario: '20000.00', porTransacao: '10000.00', noturno: '1000.00' });
      }
      if (url.pathname.endsWith('/pesquisa')) {
        return Response.json({ mensagem: 'Registro de cobrança indisponível.' }, { status: 503 });
      }
      if (url.pathname.endsWith('/consulta') && url.searchParams.get('codigo') === codigo) {
        return Response.json({
          identificador,
          linhaDigitavel: '00190500954014481606906809350314716470000010000',
          beneficiario: 'Beneficiário de teste',
          valorNominal: '100.00',
          vencimento: '2026-12-01',
          situacao: 'EM_ABERTO',
          rejeicao: null,
        });
      }
      if (url.pathname.endsWith('/confirmacao')) {
        return Response.json(previa);
      }
      if (url.pathname.endsWith('/confirmar')) {
        return Response.json({
          situacao: 'PROGRAMADO',
          data: '2026-12-01',
          agendamento: 'agendamento-1',
        });
      }
      return new Response(null, { status: 404 });
    });
    vi.stubGlobal('fetch', requisicoes);
    const roteador = createMemoryRouter(
      [
        {
          path: '/',
          Component: ContextoDeTeste,
          hydrateFallbackElement: <p>Carregando boletos</p>,
          children: rotasBoleto,
        },
      ],
      { initialEntries: ['/operacoesbancarias/boleto/pesquisa'] },
    );
    render(
      <QueryClientProvider client={clienteConsultas}>
        <RouterProvider router={roteador} />
      </QueryClientProvider>,
    );

    expect(
      await screen.findByText('Registro de cobrança indisponível.', undefined, { timeout: 5000 }),
    ).toBeInTheDocument();
    const usuario = userEvent.setup();
    await usuario.type(screen.getByLabelText('Linha digitável ou código de barras'), codigo);
    await usuario.click(screen.getByRole('button', { name: 'Consultar boleto' }));
    expect(await screen.findByText('Total a pagar')).toBeInTheDocument();
    await screen.findByRole('option', { name: '0001 / 1000000001' });
    await usuario.selectOptions(screen.getByLabelText('Conta pagadora'), 'conta-1');
    await usuario.click(screen.getByRole('button', { name: 'Confirmar pagamento' }));

    expect(await screen.findByText('Agendado para 01/12/2026.')).toBeInTheDocument();
    await waitFor(() =>
      expect(requisicoes).toHaveBeenCalledWith(
        `/backend/operacoesbancarias/boleto/${identificador}/confirmar`,
        expect.objectContaining({
          method: 'POST',
          body: expect.any(String),
        }),
      ),
    );
    const confirmacao = requisicoes.mock.calls.find(([entrada]) =>
      String(entrada).endsWith('/confirmar'),
    );
    const envio = confirmacao?.[1];
    expect(JSON.parse(String(envio?.body))).toEqual({
      requisicao: expect.stringMatching(/^[0-9a-f-]{36}$/),
      conta: 'conta-1',
      previa,
      rejeicao: null,
    });
  }, 12000);

  it('abre o formulário quando a autorização do beneficiário responde sem conteúdo', async () => {
    const requisicao = vi.fn(async () => new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', requisicao);
    const caminho = `/operacoesbancarias/boleto/${identificador}/interposicao`;
    const roteador = createMemoryRouter(
      [{
        path: '/',
        Component: ContextoDeTeste,
        hydrateFallbackElement: <p>Carregando recurso</p>,
        children: rotasBoleto,
      }],
      { initialEntries: [caminho] },
    );
    render(
      <QueryClientProvider client={clienteConsultas}>
        <RouterProvider router={roteador} />
      </QueryClientProvider>,
    );

    expect(await screen.findByRole('heading', { name: 'Recurso do beneficiário' })).toBeInTheDocument();
    expect(screen.getByLabelText('Justificativa')).toBeInTheDocument();
    expect(requisicao).toHaveBeenCalledWith(`/backend${caminho}`, expect.objectContaining({ method: 'GET' }));
  });
});
