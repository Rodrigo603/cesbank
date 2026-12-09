import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Route, Routes } from 'react-router';
import { clienteConsultas, NotificacoesProvider } from '../../../d5';
import { FormularioPagamento } from './FormularioPagamento';
import { DetalheAgendamento } from './DetalheAgendamento';
import { ListaAgendamentos } from './ListaAgendamentos';
import {
  consultaAgendamentos,
  consultaInclusao,
  consultaDetalhe,
  agendamentoApi,
  reais,
} from './agendamento.api';
import { consultaInclusao as consultaContas } from '../../operacoesbancarias/transferencia/transferencia.api';
import type { Detalhe, Ocorrencia } from './agendamento.api';
const referencias = {
  hoje: '2026-11-30',
  frequencias: ['AVULSA', 'DIARIA', 'SEMANAL', 'MENSAL'] as const,
  tipos: ['PIX', 'TRANSFERENCIA', 'BOLETO'] as const,
};
function formulario(enviar = vi.fn()) {
  render(
    <FormularioPagamento
      referencias={{
        ...referencias,
        frequencias: [...referencias.frequencias],
        tipos: [...referencias.tipos],
      }}
      ocupado={false}
      enviar={enviar}
    />,
  );
  return enviar;
}
async function preencher() {
  const u = userEvent.setup();
  await u.type(screen.getByLabelText('Conta de origem'), 'conta1');
  await u.type(screen.getByLabelText('Chave Pix do destinatário'), 'chave@exemplo.com');
  await u.type(screen.getByLabelText('Valor (R$)'), '100,50');
  // Eventos de date usam o formato ISO, sem depender do teclado/localidade.
  const { fireEvent } = await import('@testing-library/react');
  fireEvent.change(screen.getByLabelText('Data de execução'), { target: { value: '2026-12-01' } });
  return u;
}
const ocorrencia: Ocorrencia = {
  identificador: '1',
  numero: 1,
  nominal: '2026-12-01',
  execucao: '2026-12-01',
  tipo: 'PIX',
  destino: 'chave@exemplo.com',
  valor: '100.00',
  situacao: 'PENDENTE',
  tentativas: [],
  transacao: null,
  avisoConfirmado: false,
};
function detalhe(ocorrencias: Ocorrencia[]) {
  const d: Detalhe = {
    identificador: '1',
    conta: 'conta1',
    frequencia: 'MENSAL',
    inicio: '2026-12-01',
    encerrado: false,
    hoje: '2026-11-30',
    diaUtilAnterior: false,
    ocorrencias,
  };
  clienteConsultas.setQueryData(consultaDetalhe('1').queryKey, d);
  clienteConsultas.setQueryDefaults(['F004'], { staleTime: Infinity });
  render(
    <QueryClientProvider client={clienteConsultas}>
      <MemoryRouter initialEntries={['/agendamento/1']}>
        <NotificacoesProvider>
          <Routes>
            <Route path="/agendamento/:identificador" element={<DetalheAgendamento />} />
          </Routes>
        </NotificacoesProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
afterEach(() => {
  clienteConsultas.clear();
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});
describe('F004 — regras e interface', () => {
  it('reúne cadastro e histórico sem impedir a consulta dos agendamentos existentes', () => {
    clienteConsultas.setQueryDefaults(['F004'], { staleTime: Infinity });
    clienteConsultas.setQueryDefaults(['F002'], { staleTime: Infinity });
    clienteConsultas.setQueryData(consultaInclusao.queryKey, {
      ...referencias,
      frequencias: [...referencias.frequencias],
      tipos: [...referencias.tipos],
    });
    clienteConsultas.setQueryData(consultaContas.queryKey, {
      contas: { projecoes: [], total: 0 },
      tiposChave: [],
      formas: [],
      tetos: { diario: '20000.00', porTransacao: '10000.00', noturno: '1000.00' },
    });
    clienteConsultas.setQueryData(consultaAgendamentos().queryKey, {
      agendamentos: [
        {
          identificador: '1',
          conta: '10',
          inicio: '2026-12-01',
          frequencia: 'MENSAL',
          encerrado: false,
        },
      ],
      total: 1,
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <ListaAgendamentos />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(screen.getByRole('heading', { name: 'Novo agendamento' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Antes de agendar' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ver ocorrências e histórico' })).toHaveAttribute(
      'href',
      '/agendamentos/agendamento/1/visualizacao',
    );
  });

  it('cria recorrência mensal com término finito e valor decimal textual', async () => {
    const enviar = formulario();
    const u = await preencher();
    await u.selectOptions(screen.getByLabelText('Recorrência'), 'MENSAL');
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(
        expect.objectContaining({
          frequencia: 'MENSAL',
          quantidade: 3,
          valor: '100.50',
          conta: 'conta1',
          destino: 'f2:pix:EMAIL:chave@exemplo.com',
        }),
      ),
    );
    expect(enviar.mock.calls[0]![0]).not.toHaveProperty('fim');
  });
  it('envia os dados bancários no formato exigido pelo executor', async () => {
    const enviar = formulario();
    const u = await preencher();
    await u.selectOptions(screen.getByLabelText('Tipo de pagamento'), 'TRANSFERENCIA');
    await u.type(screen.getByLabelText('Instituição (ISPB)'), '12345678');
    await u.type(screen.getByLabelText('Agência de destino'), '0001');
    await u.type(screen.getByLabelText('Número da conta de destino'), '2000000001');
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(
        expect.objectContaining({ destino: 'f2:conta:12345678:0001:2000000001' }),
      ),
    );
  });
  it('recusa valor zero', async () => {
    const enviar = formulario();
    const u = await preencher();
    await u.clear(screen.getByLabelText('Valor (R$)'));
    await u.type(screen.getByLabelText('Valor (R$)'), '0,00');
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(enviar).not.toHaveBeenCalled();
  });
  it('avulso não envia campos ocultos de recorrência', async () => {
    const enviar = formulario();
    const u = await preencher();
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    await waitFor(() => expect(enviar).toHaveBeenCalled());
    expect(enviar.mock.calls[0]![0]).not.toHaveProperty('quantidade');
    expect(enviar.mock.calls[0]![0]).not.toHaveProperty('fim');
  });
  it('edição individual preserva escopo da série', () => {
    render(
      <FormularioPagamento
        referencias={{ hoje: '2026-11-30', frequencias: [], tipos: ['PIX'] }}
        existente={ocorrencia}
        ocupado={false}
        enviar={vi.fn()}
      />,
    );
    expect(screen.queryByLabelText('Conta de origem')).not.toBeInTheDocument();
    expect(screen.queryByLabelText('Recorrência')).not.toBeInTheDocument();
    expect(screen.getByDisplayValue('100.00')).toBeInTheDocument();
  });
  it('histórico executado exibe transação e não permite alterar ou cancelar', () => {
    detalhe([
      {
        ...ocorrencia,
        situacao: 'EXECUTADA',
        transacao: 'transacao1',
        tentativas: [{ instante: '2026-12-01T12:00:00Z', motivo: 'Efetivada' }],
      },
    ]);
    expect(screen.getByText('Transação: transacao1')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancelar' })).not.toBeInTheDocument();
  });
  it('filtra histórico por situação sem mudar operações', async () => {
    detalhe([
      ocorrencia,
      {
        ...ocorrencia,
        identificador: '2',
        numero: 2,
        situacao: 'FALHADA',
        destino: 'outro-destino',
      },
    ]);
    const u = userEvent.setup();
    await u.selectOptions(screen.getByLabelText('Situação'), 'EXECUTADA');
    expect(screen.getByText('Nenhuma ocorrência para estes filtros.')).toBeInTheDocument();
  });
  it('cancelamento solicita confirmação antes de chamar a API', async () => {
    detalhe([ocorrencia]);
    const cancelar = vi.spyOn(agendamentoApi, 'cancelar').mockResolvedValue(undefined);
    const atualizar = vi.spyOn(clienteConsultas, 'invalidateQueries').mockResolvedValue();
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(cancelar).not.toHaveBeenCalled();
    await u.click(screen.getByRole('button', { name: 'Confirmar' }));
    await waitFor(() => expect(cancelar).toHaveBeenCalledWith('1', '1'));
    expect(atualizar).toHaveBeenCalled();
  });
  it('mantém centavos de valores grandes na exibição', () => {
    expect(reais('999999999999999.99')).toBe('R$ 999.999.999.999.999,99');
  });
  it('envia JSON com dinheiro textual e UUID sem cliente fornecido pelo navegador', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('{"identificador":"1"}', { status: 200 }));
    vi.stubGlobal('fetch', fetch);
    await agendamentoApi.incluir({
      requisicao: 'd83a8085-d6df-4d3a-9961-d42d46cacde0',
      conta: 'conta1',
      tipo: 'PIX',
      destino: 'chave',
      valor: '100.50',
      data: '2026-12-01',
      frequencia: 'AVULSA',
      diaUtilAnterior: false,
    });
    const opcoes = fetch.mock.calls[0]![1] as RequestInit;
    expect(opcoes.method).toBe('POST');
    const corpo = JSON.parse(opcoes.body as string);
    expect(corpo.valor).toBe('100.50');
    expect(corpo).not.toHaveProperty('cliente');
    expect((opcoes.headers as Record<string, string>)['Content-Type']).toBe('application/json');
    expect(fetch.mock.calls[0]![0]).toContain('/programar');
  });
  it('permite editar depois de tentativa e preserva acesso à edição de cancelada', () => {
    detalhe([
      { ...ocorrencia, tentativas: [{ instante: '2026-12-01T12:00:00Z', motivo: 'Temporário' }] },
      { ...ocorrencia, identificador: '2', numero: 2, situacao: 'CANCELADA' },
    ]);
    expect(screen.getAllByRole('link', { name: 'Editar' })).toHaveLength(2);
  });
  it('aceita alteração do valor mantendo a data existente, inclusive após o dia previsto', async () => {
    const enviar = vi.fn();
    render(
      <FormularioPagamento
        referencias={{ hoje: '2026-12-02', frequencias: [], tipos: ['PIX'] }}
        existente={{ ...ocorrencia, situacao: 'FALHADA' }}
        ocupado={false}
        enviar={enviar}
      />,
    );
    fireEvent.change(screen.getByLabelText('Valor (R$)'), { target: { value: '20,50' } });
    await userEvent.click(screen.getByRole('button', { name: 'Salvar alteração' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(
        expect.objectContaining({ valor: '20.50', data: '2026-12-01' }),
      ),
    );
  });
  it('aceita quantidade maior que mil, sem teto inventado', async () => {
    const enviar = formulario();
    const u = await preencher();
    await u.selectOptions(screen.getByLabelText('Recorrência'), 'DIARIA');
    fireEvent.change(screen.getByLabelText('Número de ocorrências'), { target: { value: '1001' } });
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(expect.objectContaining({ quantidade: 1001 })),
    );
  });
  it('recusa criação para hoje mesmo com valor positivo', async () => {
    const enviar = formulario();
    const u = await preencher();
    fireEvent.change(screen.getByLabelText('Data de execução'), {
      target: { value: referencias.hoje },
    });
    await u.click(screen.getByRole('button', { name: 'Criar agendamento' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(enviar).not.toHaveBeenCalled();
  });
});
