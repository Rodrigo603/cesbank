import { fireEvent, render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { NotificacoesProvider } from '../../../d5';
import { Faturas } from './Faturas';
import { consultaFaturas, consultaFaturasFechadas, type Fatura } from './fatura.api';

const CARTAO = '5f0c2a1e-7b3d-4c8e-9a6f-2d1b0e4c3a50';

const aberta: Fatura = {
  identificador: '2',
  cartaoCredito: CARTAO,
  ciclo: '2026-12',
  situacao: 'ABERTA',
  dataFechamento: '2026-12-25',
  dataVencimento: '2027-01-10',
  disponivel: false,
  dataDisponibilizacao: '2026-12-25',
  diasAntecedencia: 16,
  valorTotal: 280,
  valorMinimo: null,
  lancamentos: [
    {
      tipo: 'COMPRA',
      data: '2026-11-20',
      descricao: 'Loja Exemplo, parcela 2 de 3',
      valor: 200,
      compra: '1',
      suspenso: false,
    },
  ],
  historico: [{ situacao: 'ABERTA', momento: '2026-11-26T10:00:00', responsavel: 'sistema' }],
  valorPago: 0,
  valorEmProcessamento: 0,
  valorAPagar: 0,
  minimoAPagar: 0,
  saldoTransferido: null,
  pagamentos: [],
  bloqueouCartao: false,
};

const fechada: Fatura = {
  ...aberta,
  identificador: '1',
  ciclo: '2026-11',
  situacao: 'FECHADA',
  dataFechamento: '2026-11-25',
  dataVencimento: '2026-12-10',
  disponivel: true,
  dataDisponibilizacao: '2026-11-25',
  diasAntecedencia: 15,
  valorTotal: 350,
  valorMinimo: 52.5,
  lancamentos: [
    {
      tipo: 'COMPRA',
      data: '2026-11-20',
      descricao: 'Loja Exemplo, parcela 1 de 3',
      valor: 200,
      compra: '1',
      suspenso: false,
    },
    {
      tipo: 'COMPRA',
      data: '2026-11-25',
      descricao: 'Padaria',
      valor: 150,
      compra: '2',
      suspenso: false,
    },
  ],
  historico: [
    { situacao: 'ABERTA', momento: '2026-10-26T00:05:00', responsavel: 'sistema' },
    { situacao: 'FECHADA', momento: '2026-11-26T00:05:00', responsavel: 'sistema' },
  ],
  valorPago: 0,
  valorEmProcessamento: 52.5,
  valorAPagar: 297.5,
  minimoAPagar: 0,
  saldoTransferido: null,
  pagamentos: [
    {
      forma: 'MINIMO',
      valor: 52.5,
      momentoRegistro: '2026-11-26T10:00:00',
      responsavel: 'u',
      momentoLiquidacao: null,
      liquidado: false,
      dataPrevistaLiquidacao: '2026-11-27',
    },
  ],
};

describe('F011 — faturas', () => {
  afterEach(() => clienteConsultas.clear());

  it('mostra a prévia da fatura aberta e os lançamentos e o histórico da fechada', () => {
    clienteConsultas.setQueryData(consultaFaturas.queryKey, {
      cartoes: [
        {
          identificador: CARTAO,
          conta: '0001-0007654321',
          situacao: 'ATIVO',
          validade: '2031-12',
          limiteTotal: 20000,
          limiteUtilizado: 600,
          limiteDisponivel: 19400,
        },
      ],
      hoje: '2026-11-26',
      abertas: [aberta],
    });
    clienteConsultas.setQueryData(consultaFaturasFechadas.queryKey, {
      resultado: { total: 1, projecoes: [fechada] },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <Faturas />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByText('Fatura aberta de dez/2026, total parcial')).toBeInTheDocument();
    expect(screen.getByText('Loja Exemplo, parcela 2 de 3')).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: /52,50/ })).toBeInTheDocument();
    expect(screen.queryByText('Padaria')).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Ver lançamentos' }));

    expect(screen.getByText('Padaria')).toBeInTheDocument();
    expect(
      screen.getByText('Disponível desde 25/11/2026, 15 dias antes do vencimento.'),
    ).toBeInTheDocument();
    expect(screen.getByText('Fechada em 26/11/2026 00:05, por sistema')).toBeInTheDocument();
    expect(
      screen.getByText(
        /\(mínimo\) em 26\/11\/2026 10:00: em processamento, liquida em 27\/11\/2026/,
      ),
    ).toBeInTheDocument();
  });

  it('avisa do atraso e do cartão bloqueado pela fatura', () => {
    clienteConsultas.setQueryData(consultaFaturas.queryKey, {
      cartoes: [
        {
          identificador: CARTAO,
          conta: '0001-0007654321',
          situacao: 'BLOQUEADO',
          validade: '2031-12',
          limiteTotal: 20000,
          limiteUtilizado: 750,
          limiteDisponivel: 19250,
        },
      ],
      hoje: '2026-12-16',
      abertas: [aberta],
    });
    clienteConsultas.setQueryData(consultaFaturasFechadas.queryKey, {
      resultado: {
        total: 1,
        projecoes: [
          {
            ...fechada,
            situacao: 'EM_ATRASO',
            valorEmProcessamento: 0,
            valorAPagar: 350,
            minimoAPagar: 52.5,
            pagamentos: [],
            bloqueouCartao: true,
          },
        ],
      },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <Faturas />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole('alert')).toHaveTextContent(/cartão está bloqueado/);
    expect(
      screen.getByText(/venceu em 10\/12\/2026 sem o pagamento do mínimo/),
    ).toBeInTheDocument();
  });

  it('oferece o pagamento sem a opção de mínimo quando ele já foi coberto', () => {
    clienteConsultas.setQueryData(consultaFaturas.queryKey, {
      cartoes: [],
      hoje: '2026-11-26',
      abertas: [],
    });
    clienteConsultas.setQueryData(consultaFaturasFechadas.queryKey, {
      resultado: { total: 1, projecoes: [fechada] },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <Faturas />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole('heading', { name: 'Pagar a fatura de nov/2026' })).toBeInTheDocument();
    expect(screen.getByLabelText(/^Total: R\$\s297,50$/)).toBeChecked();
    expect(screen.queryByLabelText(/^Mínimo/)).not.toBeInTheDocument();
    fireEvent.click(screen.getByLabelText('Outro valor'));
    expect(screen.getByLabelText('Valor do pagamento (R$)')).toBeInTheDocument();
  });
});
