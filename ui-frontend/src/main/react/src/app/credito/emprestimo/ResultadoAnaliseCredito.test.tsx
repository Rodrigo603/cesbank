import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { ResultadoAnaliseCredito } from './ResultadoAnaliseCredito';
import { emprestimoApi } from './emprestimo.api';
import { ErroHttp } from '../../../d5/api';
import type { Proposta } from './emprestimo.api';

const { chamarApi } = vi.hoisted(() => ({ chamarApi: vi.fn() }));
vi.mock('../../../d5', async (original) => ({
  ...(await original<typeof import('../../../d5')>()),
  chamarApi,
}));
const proposta: Proposta = {
  identificador: 'proposta-7',
  situacao: 'APROVADA',
  valor: '1000.00',
  meses: 12,
  jurosMensais: '0.01',
  parcela: '88.85',
  total: '1066.20',
  tarifa: '20.00',
  tributo: '5.00',
  liquido: '975.00',
  cetMensal: '0.02',
  cetAnual: '0.27',
  expiraEm: '2099-01-01T00:00:00Z',
  parcelas: [],
};
function exibir(situacao = 'APROVADA', extras: Partial<Proposta> = {}) {
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: 0 } } });
  render(
    <QueryClientProvider client={cliente}>
      <MemoryRouter>
        <ResultadoAnaliseCredito
          proposta={{ ...proposta, situacao, ...extras }}
          aoAtualizar={vi.fn()}
          aoNova={vi.fn()}
        />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
function contas() {
  return {
    resultado: {
      total: 3,
      projecoes: [
        {
          identificador: '42',
          agencia: '0001',
          numero: '9876543210',
          ativa: true,
          instituicao: '12345678',
        },
        {
          identificador: '43',
          agencia: '0001',
          numero: '1111111111',
          ativa: false,
          instituicao: '12345678',
        },
        {
          identificador: '44',
          agencia: '0002',
          numero: '2222222222',
          ativa: true,
          instituicao: '87654321',
        },
      ],
    },
  };
}
describe('F9 — integração da conta de liberação', () => {
  it('permite acompanhar e cancelar o contrato aprovado antes da liberação', async () => {
    chamarApi.mockResolvedValue(contas());
    exibir('APROVADA', { contratoAssociado: '7', situacaoContrato: 'APROVADO' });
    expect(
      screen.getByRole('link', { name: 'Ver contrato e opções de cancelamento' }),
    ).toHaveAttribute('href', '/credito/contrato-emprestimo/7/visualizacao');
  });
  it('não oferece crédito depois que o contrato foi cancelado', () => {
    exibir('APROVADA', { contratoAssociado: '7', situacaoContrato: 'CANCELADO' });
    expect(screen.queryByRole('button', { name: 'Confirmar contratação' })).not.toBeInTheDocument();
    expect(
      screen.getByText(
        'Este contrato foi cancelado. Faça uma nova simulação para solicitar crédito.',
      ),
    ).toBeInTheDocument();
  });
  beforeEach(() => {
    chamarApi.mockReset();
  });
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('exibe agência e número, envia o ID de F2 e mantém o valor aceito', async () => {
    chamarApi.mockResolvedValue(contas());
    const contratar = vi
      .spyOn(emprestimoApi, 'contratar')
      .mockRejectedValue(new Error('Falha controlada no teste'));
    exibir();
    const selecao = await screen.findByRole('combobox', { name: 'Conta de liberação' });
    await screen.findByRole('option', { name: 'Agência 0001 · Conta 9876543210' });
    expect(screen.queryByRole('option', { name: /1111111111/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /2222222222/ })).not.toBeInTheDocument();
    expect(chamarApi).toHaveBeenCalledWith(
      '/backend/operacoesbancarias/conta-bancaria/pesquisa?indicePagina=0&tamanhoPagina=100',
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
    const usuario = userEvent.setup();
    await usuario.selectOptions(selecao, '42');
    await usuario.click(screen.getByRole('checkbox'));
    await usuario.click(screen.getByRole('button', { name: 'Confirmar contratação' }));
    await waitFor(() => expect(contratar).toHaveBeenCalledWith('proposta-7', '42', '1000.00'));
  });

  it('impede contratação sem conta elegível', async () => {
    chamarApi.mockResolvedValue({ resultado: { projecoes: [], total: 0 } });
    exibir();
    await screen.findByText('Nenhuma conta ativa disponível para liberação.');
    expect(screen.getByRole('button', { name: 'Confirmar contratação' })).toBeDisabled();
  });

  it('mostra carregamento e não libera contratação enquanto a consulta não terminar', async () => {
    chamarApi.mockImplementation(() => new Promise(() => {}));
    exibir();
    expect(await screen.findByText('Carregando suas contas…')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar contratação' })).toBeDisabled();
  });

  it('expõe erro e permite consultar novamente, sem usar contas antigas', async () => {
    chamarApi
      .mockRejectedValueOnce(new ErroHttp(503, { mensagem: 'Contas indisponíveis' }))
      .mockResolvedValue(contas());
    exibir();
    await screen.findByText('Contas indisponíveis');
    expect(screen.getByRole('button', { name: 'Confirmar contratação' })).toBeDisabled();
    await userEvent.click(screen.getByRole('button', { name: 'Tentar carregar contas novamente' }));
    await screen.findByRole('option', { name: /9876543210/ });
  });

  it('não consulta contas antes da aprovação da proposta', () => {
    exibir('SIMULADA');
    expect(chamarApi).not.toHaveBeenCalled();
    expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
  });

  it('consulta as próximas páginas usando o contrato de paginação de F2', async () => {
    chamarApi
      .mockResolvedValueOnce({
        resultado: { total: 2, projecoes: [contas().resultado.projecoes[0]] },
      })
      .mockResolvedValueOnce({
        resultado: {
          total: 2,
          projecoes: [
            {
              identificador: '45',
              agencia: '0002',
              numero: '3333333333',
              ativa: true,
              instituicao: '12345678',
            },
          ],
        },
      });
    exibir();
    await screen.findByRole('option', { name: /3333333333/ });
    expect(chamarApi).toHaveBeenNthCalledWith(
      2,
      '/backend/operacoesbancarias/conta-bancaria/pesquisa?indicePagina=1&tamanhoPagina=100',
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
  });

  it('não permite confirmar sem escolher conta e aceitar a oferta', async () => {
    chamarApi.mockResolvedValue(contas());
    const contratar = vi.spyOn(emprestimoApi, 'contratar');
    exibir();
    await screen.findByRole('option', { name: /9876543210/ });
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar contratação' }));
    await screen.findByText('Informe sua conta e confirme o aceite da oferta atual.');
    expect(contratar).not.toHaveBeenCalled();
  });
});
