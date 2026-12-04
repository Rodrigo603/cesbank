import { QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, Outlet } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { clienteConsultas } from '../../../d5/cliente-consultas';
import { NotificacoesProvider } from '../../../d5/NotificacoesProvider';
import { Cartoes, loader as pesquisa } from './Cartoes';
import { DetalheCartao, loader as detalhe } from './DetalheCartao';
import { consultaCartao, ROTA_CARTAO, type Cartao } from './cartao-api';

function Contexto() {
  return <NotificacoesProvider><Outlet /></NotificacoesProvider>;
}

describe('F010 · Cartões de crédito', () => {
  afterEach(() => {
    clienteConsultas.clear();
    vi.unstubAllGlobals();
  });

  it('analisa a conta, emite e ativa o cartão com a senha escolhida', async () => {
    let cartao: Cartao | null = null;
    const emitido: Cartao = {
      identificador: '8c15ecdd-6872-4912-863e-7704ac58e686', conta: '7', situacao: 'INATIVO',
      validade: '2029-12', criterioEmissao: 'Faixa aprovada', limiteTotal: '500.00', limiteDisponivel: '500.00',
      limitesPorCanal: { presencial: '500.00', naoPresencial: '500.00', aproximacao: '500.00' },
      virtuais: [], compras: [],
    };
    const requisicoes = vi.fn(async (entrada: RequestInfo | URL, opcoes?: RequestInit) => {
      const url = new URL(String(entrada), 'https://cesbank.test');
      if (url.pathname.endsWith('/pesquisa')) {
        return Response.json({ contas: [{ identificador: '7', numero: '1234' }], cartoes: cartao ? [cartao] : [] });
      }
      if (url.pathname.endsWith('/analise') && url.searchParams.get('conta') === '7') {
        return Response.json({ aprovada: true, limite: '500.00', criterio: 'Faixa aprovada' });
      }
      if (url.pathname.endsWith('/emitir') && opcoes?.method === 'POST') {
        expect(JSON.parse(String(opcoes.body))).toEqual({ conta: '7' });
        cartao = emitido;
        return Response.json(cartao, { status: 201 });
      }
      if (url.pathname.endsWith('/visualizacao') && cartao) {
        return Response.json(cartao);
      }
      if (url.pathname.endsWith('/ativar') && cartao && opcoes?.method === 'POST') {
        expect(JSON.parse(String(opcoes.body))).toEqual({ senha: '3816' });
        cartao = { ...cartao, situacao: 'ATIVO' };
        return Response.json(cartao);
      }
      return new Response(null, { status: 404 });
    });
    vi.stubGlobal('fetch', requisicoes);

    const roteador = createMemoryRouter([{
      path: '/', Component: Contexto, hydrateFallbackElement: <p>Carregando cartões</p>,
      children: [
        { path: ROTA_CARTAO + '/pesquisa', Component: Cartoes, loader: pesquisa },
        { path: ROTA_CARTAO + '/:identificador/visualizacao', Component: DetalheCartao, loader: detalhe },
      ],
    }], { initialEntries: [ROTA_CARTAO + '/pesquisa'] });
    render(<QueryClientProvider client={clienteConsultas}><RouterProvider router={roteador} /></QueryClientProvider>);
    const usuario = userEvent.setup();
    await usuario.selectOptions(await screen.findByLabelText('Conta bancária'), '7');
    await usuario.click(screen.getByRole('button', { name: 'Analisar elegibilidade' }));
    await usuario.click(await screen.findByRole('button', { name: 'Emitir cartão' }));
    await usuario.type(await screen.findByLabelText('Nova senha do cartão'), '3816');
    expect(roteador.state.location.pathname).toBe(ROTA_CARTAO + '/' + emitido.identificador + '/visualizacao');
    await usuario.click(screen.getByRole('button', { name: 'Ativar cartão' }));
    expect(await screen.findByRole('heading', { name: 'Simular compra' })).toBeInTheDocument();
    expect(clienteConsultas.getQueryData(consultaCartao(emitido.identificador).queryKey)).toMatchObject({
      situacao: 'ATIVO',
    });
  });
});
