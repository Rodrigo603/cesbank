import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClientProvider } from '@tanstack/react-query';
import { createMemoryRouter, Outlet, RouterProvider } from 'react-router';
import { clienteConsultas, ErroHttp, NotificacoesProvider } from '../../../d5';
import { Notificacoes } from '../../../d5/bootstrap/Notificacoes';
import { consultaInclusao as consultaContas } from '../../operacoesbancarias/transferencia/transferencia.api';
import { consultaAlteracao } from './favorito.api';
import { TransferirFavorito } from './TransferirFavorito';
import { transferenciaFavoritoApi } from './transferencia-favorito.api';

const destino = {
  destino: { tipo: 'PIX' as const, tipoChave: 'EMAIL', chave: 'ana@exemplo.com' },
  identificadorDestino: '12345678:0001:2000000001',
  nomeTitular: 'Ana S.',
};
const favorito = { agregado: { identificador: '1', apelido: 'Ana', destino, invalido: false } };
function preparar(semContas = false) {
  const contas = {
    contas: {
      projecoes: semContas
        ? []
        : [
            {
              identificador: '10',
              agencia: '0001',
              numero: '1000000001',
              ativa: true,
              moeda: 'BRL',
              instituicao: '12345678',
              tipoConta: 'CACC',
              saldo: '5000.00',
              bloqueado: '0.00',
              saldoDisponivel: '5000.00',
              limiteDiario: '20000.00',
              limitePorTransacao: '10000.00',
              limiteNoturno: '1000.00',
            },
          ],
      total: semContas ? 0 : 1,
    },
    tiposChave: [],
    formas: [],
    tetos: { diario: '20000.00', porTransacao: '10000.00', noturno: '1000.00' },
  };
  clienteConsultas.setQueryDefaults(['F008'], { staleTime: Infinity });
  clienteConsultas.setQueryDefaults(['F002'], { staleTime: Infinity });
  clienteConsultas.setQueryData(consultaAlteracao('1').queryKey, favorito);
  clienteConsultas.setQueryData(consultaContas.queryKey, contas);
  vi.stubGlobal(
    'fetch',
    vi.fn(
      async (url: string) =>
        new Response(
          JSON.stringify(String(url).includes('/transferencia/inclusao') ? contas : favorito),
          { headers: { 'Content-Type': 'application/json' } },
        ),
    ),
  );
  vi.spyOn(transferenciaFavoritoApi, 'previsualizar').mockResolvedValue({
    destino,
    invalido: false,
    recebedor: {
      nomeRecebedor: 'Ana S.',
      documentoRecebedor: '***123456**',
      instituicao: '12345678',
      tipoConta: 'CACC',
      forma: 'CHAVE_PIX',
    },
  });
  const roteador = createMemoryRouter(
    [
      {
        Component: () => (
          <NotificacoesProvider>
            <Notificacoes />
            <Outlet />
          </NotificacoesProvider>
        ),
        children: [
          {
            path: '/favoritos/favorito/:identificador/transferencia',
            Component: TransferirFavorito,
          },
          {
            path: '/operacoesbancarias/transferencia/:identificador/visualizacao',
            element: <p>Detalhe da transferência</p>,
          },
        ],
      },
    ],
    { initialEntries: ['/favoritos/favorito/1/transferencia'] },
  );
  render(
    <QueryClientProvider client={clienteConsultas}>
      <RouterProvider router={roteador} />
    </QueryClientProvider>,
  );
}
async function conferir() {
  const u = userEvent.setup();
  await u.selectOptions(screen.getByLabelText('Conta de origem'), '10');
  await u.type(screen.getByLabelText('Valor'), '150,50');
  await u.click(screen.getByRole('button', { name: 'Conferir destinatário' }));
  return u;
}
afterEach(() => {
  clienteConsultas.clear();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

it('só transfere após confirmação e envia o retrato confirmado com valor textual', async () => {
  preparar();
  const confirmar = vi.spyOn(transferenciaFavoritoApi, 'confirmar').mockResolvedValue({
    identificador: 'E1',
    situacao: 'EFETIVADA',
    invalido: false,
    mensagem: 'Transferência efetivada',
  });
  const u = await conferir();
  await screen.findByText('Ana S.');
  expect(confirmar).not.toHaveBeenCalled();
  await u.click(screen.getByRole('button', { name: 'Confirmar transferência' }));
  await waitFor(() =>
    expect(confirmar).toHaveBeenCalledWith(
      '1',
      expect.objectContaining({
        contaOrigem: '10',
        valor: { valor: '150.50', moeda: 'BRL' },
        destinoConfirmado: destino,
        confirmado: true,
      }),
    ),
  );
  expect(confirmar.mock.calls[0][1]).not.toHaveProperty('cliente');
  await screen.findByText('Detalhe da transferência');
});

it('destino inexistente na prévia impede confirmação financeira', async () => {
  preparar();
  vi.mocked(transferenciaFavoritoApi.previsualizar).mockResolvedValue({
    destino,
    invalido: true,
    recebedor: null,
  });
  const confirmar = vi.spyOn(transferenciaFavoritoApi, 'confirmar');
  await conferir();
  await screen.findByText('Favorito inválido. Revalide o destino na lista de favoritos.');
  expect(confirmar).not.toHaveBeenCalled();
});

it('invalidação retornada na confirmação preserva a orientação para revalidar', async () => {
  preparar();
  vi.spyOn(transferenciaFavoritoApi, 'confirmar').mockRejectedValue(
    new ErroHttp(422, {
      invalido: true,
      mensagem: 'Destino inexistente',
    }),
  );
  const u = await conferir();
  await u.click(await screen.findByRole('button', { name: 'Confirmar transferência' }));
  await screen.findByText('Favorito inválido. Revalide o destino na lista de favoritos.');
});

it('não oferece transferência sem uma conta própria ativa em reais', () => {
  preparar(true);
  expect(screen.getByRole('button', { name: 'Conferir destinatário' })).toBeDisabled();
  expect(
    screen.getByText('Nenhuma conta própria ativa em reais está disponível.'),
  ).toBeInTheDocument();
});
