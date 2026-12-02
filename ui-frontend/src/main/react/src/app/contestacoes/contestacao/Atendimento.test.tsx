import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { NotificacoesProvider } from '../../../d5';
import { Atendimento } from './Atendimento';
import {
  consultaAtendimento,
  consultaMinhasContestacoes,
  type Contestacao,
} from './contestacao.api';

const base: Contestacao = {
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
  indicioFraude: true,
  abertaEm: '2026-12-01T10:00:00',
  prazoResposta: '2026-12-15',
  situacao: 'EM_ANALISE',
  historico: [],
  prorrogada: false,
  justificativaProrrogacao: null,
  justificativaDecisao: null,
  devolucao: null,
  bloqueio: null,
};

describe('F012 — atendimento do analista', () => {
  afterEach(() => clienteConsultas.clear());

  it('mostra o prazo vencido, a decisão da ocorrência em análise e a devolução efetivada', () => {
    clienteConsultas.setQueryData(consultaAtendimento.queryKey, {
      hoje: '2026-12-16',
      motivos: [
        { codigo: 'MD06', descricao: 'Pedida pelo usuário recebedor' },
        { codigo: 'BE08', descricao: 'Falha operacional da instituição' },
        { codigo: 'FR01', descricao: 'Fundada suspeita de fraude' },
      ],
    });
    clienteConsultas.setQueryData(consultaMinhasContestacoes.queryKey, {
      resultado: {
        total: 2,
        projecoes: [
          base,
          {
            ...base,
            protocolo: '2026-0000000002',
            situacao: 'PROCEDENTE',
            devolucao: {
              motivo: 'FR01',
              valor: 250,
              solicitadaEm: '2026-12-02T09:00:00',
              iniciarAte: '2026-12-05T09:00:00',
              efetivarAte: '2026-12-05T15:00:00',
              efetivadaEm: '2026-12-02T09:00:00',
              efetivada: true,
            },
          },
        ],
      },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <Atendimento />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByText('vencido')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Registrar decisão' })).toBeInTheDocument();
    expect(screen.getByRole('combobox')).toHaveValue('MD06');
    expect(
      screen.getByText(/Efetivada em 02\/12\/2026 09:00 como crédito na fatura/),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Encerrar ocorrência' })).toBeInTheDocument();
  });
});
