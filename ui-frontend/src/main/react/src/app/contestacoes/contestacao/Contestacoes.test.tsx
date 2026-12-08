import { fireEvent, render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { NotificacoesProvider } from '../../../d5';
import { Contestacoes } from './Contestacoes';
import { consultaContestacoes, consultaMinhasContestacoes } from './contestacao.api';

describe('F012 — contestações', () => {
  afterEach(() => clienteConsultas.clear());

  it('lista as compras contestáveis, os avisos e as contestações com o protocolo', () => {
    clienteConsultas.setQueryData(consultaContestacoes.queryKey, {
      contestaveis: [
        {
          objeto: {
            tipo: 'COMPRA_CARTAO',
            referencia: '1',
            titular: 'u',
            descricao: 'Loja Exemplo em 30/11/2026',
            valor: 600,
            data: '2026-11-30',
          },
          protocoloEmAberto: '2026-0000000001',
        },
        {
          objeto: {
            tipo: 'COMPRA_CARTAO',
            referencia: '2',
            titular: 'u',
            descricao: 'Mercado Bom Preço em 30/11/2026',
            valor: 1200,
            data: '2026-11-30',
          },
          protocoloEmAberto: null,
        },
      ],
      transacoes: [],
      notificacoes: [
        {
          mensagem:
            'Contestação 2026-0000000001 aberta: Loja Exemplo em 30/11/2026, R$ 600,00. Resposta até 15/12/2026.',
          momento: '2026-12-01T10:00:00',
        },
      ],
      hoje: '2026-12-01',
      prazoContestacaoDias: 80,
      prazoAnaliseDiasUteis: 10,
    });
    clienteConsultas.setQueryData(consultaMinhasContestacoes.queryKey, {
      resultado: {
        total: 1,
        projecoes: [
          {
            protocolo: '2026-0000000001',
            cliente: 'u',
            objeto: {
              tipo: 'COMPRA_CARTAO',
              referencia: '1',
              titular: 'u',
              descricao: 'Loja Exemplo em 30/11/2026',
              valor: 600,
              data: '2026-11-30',
            },
            motivo: 'Não reconheço',
            indicioFraude: false,
            abertaEm: '2026-12-01T10:00:00',
            prazoResposta: '2026-12-15',
            situacao: 'ABERTA',
            historico: [],
            prorrogada: false,
            justificativaProrrogacao: null,
            justificativaDecisao: null,
            devolucao: null,
            bloqueio: null,
          },
        ],
      },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter initialEntries={['/contestacoes/contestacao/contestacoes?compra=2']}>
          <NotificacoesProvider>
            <Contestacoes />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole('combobox')).toHaveValue('2');
    expect(
      screen.getByRole('option', { name: /Loja Exemplo.*em contestação: 2026-0000000001/ }),
    ).toBeDisabled();
    expect(screen.getByText(/Resposta até 15\/12\/2026\./)).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: '2026-0000000001' })).toBeInTheDocument();
    expect(screen.getByText('Aberta')).toBeInTheDocument();
  });

  it('contesta uma transferência e mostra o valor bloqueado na conta que recebeu', () => {
    const transferencia = {
      tipo: 'TRANSACAO_CONTA' as const,
      referencia: 'E12345678202612011700aB3xY9kL2mQ',
      titular: 'u',
      descricao: 'Transferência para Loja Exemplo em 01/12/2026',
      valor: 150,
      data: '2026-12-01',
    };
    clienteConsultas.setQueryData(consultaContestacoes.queryKey, {
      contestaveis: [],
      transacoes: [{ objeto: transferencia, protocoloEmAberto: '2026-0000000002' }],
      notificacoes: [],
      hoje: '2026-12-01',
      prazoContestacaoDias: 80,
      prazoAnaliseDiasUteis: 10,
    });
    clienteConsultas.setQueryData(consultaMinhasContestacoes.queryKey, {
      resultado: {
        total: 1,
        projecoes: [
          {
            protocolo: '2026-0000000002',
            cliente: 'u',
            objeto: transferencia,
            motivo: 'Golpe',
            indicioFraude: true,
            abertaEm: '2026-12-01T15:00:00',
            prazoResposta: '2026-12-15',
            situacao: 'ABERTA',
            historico: [],
            prorrogada: false,
            justificativaProrrogacao: null,
            justificativaDecisao: null,
            devolucao: null,
            bloqueio: {
              valor: 150,
              bloqueadoEm: '2026-12-01T15:00:00',
              liberadoEm: null,
              liberado: false,
            },
          },
        ],
      },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter initialEntries={['/contestacoes/contestacao/contestacoes?transacao=x']}>
          <NotificacoesProvider>
            <Contestacoes />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole('radio', { name: 'Transferência da conta' })).toBeChecked();
    expect(
      screen.getByRole('option', { name: /Loja Exemplo.*em contestação: 2026-0000000002/ }),
    ).toBeDisabled();
    expect(screen.getByText(/valor fica bloqueado na conta de quem recebeu/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Ver histórico' }));
    expect(
      screen.getByText(/bloqueados na conta que recebeu desde 01\/12\/2026/),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('radio', { name: 'Compra do cartão' }));
    expect(screen.getByText(/Nenhuma compra nos últimos 80 dias/)).toBeInTheDocument();
  });

  it('mostra só os avisos mais recentes e abre os outros numa janela', () => {
    const aviso = (n: number) => ({
      mensagem: `Contestação 2026-000000000${n} aberta.`,
      momento: `2026-12-0${n}T10:00:00`,
    });
    clienteConsultas.setQueryData(consultaContestacoes.queryKey, {
      contestaveis: [],
      transacoes: [],
      notificacoes: [aviso(3), aviso(2), aviso(1)],
      hoje: '2026-12-03',
      prazoContestacaoDias: 80,
      prazoAnaliseDiasUteis: 10,
    });
    clienteConsultas.setQueryData(consultaMinhasContestacoes.queryKey, {
      resultado: { total: 0, projecoes: [] },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <Contestacoes />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByText('Contestação 2026-0000000003 aberta.')).toBeInTheDocument();
    expect(screen.queryByText('Contestação 2026-0000000001 aberta.')).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Ver mais 1 aviso' }));
    const janela = screen.getByRole('dialog', { name: 'Todos os avisos' });
    expect(janela).toHaveTextContent('Contestação 2026-0000000001 aberta.');

    fireEvent.click(screen.getByRole('button', { name: 'Fechar' }));
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
});
