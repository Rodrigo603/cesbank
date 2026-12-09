import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas, NotificacoesProvider } from '../../../d5';
import { Notificacoes } from '../../../d5/bootstrap/Notificacoes';
import { FormularioExtrato } from './FormularioExtrato';
import { FormularioSegundaVia } from './FormularioSegundaVia';
import { ExtratoBancario } from './ExtratoBancario';
import { HistoricoDocumentos } from './HistoricoDocumentos';
import * as api from './documento.api';
import type { Previa, Referencias, Solicitacao } from './documento.api';
const referencias: Referencias = {
  tipos: ['PIX', 'TRANSFERENCIA'],
  naturezas: ['CREDITO', 'DEBITO'],
  formatos: ['PDF', 'CSV'],
  hoje: '2026-11-30',
  prazoDias: 30,
};

it('seleciona a conta pelo número exibido e envia seu identificador interno', async () => {
  const enviar = vi.fn();
  render(
    <FormularioExtrato
      referencias={referencias}
      ocupado={false}
      enviar={enviar}
      contas={[
        {
          identificador: '10',
          instituicao: '12345678',
          agencia: '0001',
          numero: '1000000001',
          tipoConta: 'CACC',
          ativa: true,
          moeda: 'BRL',
          saldo: '1000.00',
          bloqueado: '0.00',
          saldoDisponivel: '1000.00',
          limiteDiario: '20000.00',
          limitePorTransacao: '10000.00',
          limiteNoturno: '1000.00',
        },
      ]}
    />,
  );
  const u = userEvent.setup();
  await u.selectOptions(
    screen.getByLabelText('Conta'),
    screen.getByRole('option', { name: 'Agência 0001 · Conta 1000000001' }),
  );
  await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
  await waitFor(() =>
    expect(enviar).toHaveBeenCalledWith(expect.objectContaining({ conta: '10' })),
  );
});
const previa: Previa = {
  conta: { identificador: 'conta1', agencia: '0001', numero: '12345-6', titular: 'Titular' },
  filtro: {
    periodo: { inicio: '2026-11-01', fim: '2026-11-30' },
    tipos: ['PIX'],
    natureza: 'DEBITO',
  },
  emitidoEm: '2026-11-30T12:00:00Z',
  lancamentos: [
    {
      identificador: 't1',
      instante: '2026-11-29T12:00:00Z',
      tipo: 'PIX',
      natureza: 'DEBITO',
      descricao: 'Pix de exemplo',
      situacao: 'CONCLUIDA',
      valor: '100.50',
      contraparte: { nome: 'João', documento: '***25', conta: '...45-6' },
      autenticacao: 'AUT-1',
    },
  ],
};
const gerada: Solicitacao = {
  identificador: '1',
  protocolo: 'protocolo1',
  conta: 'conta1',
  tipo: 'EXTRATO',
  formato: 'CSV',
  solicitadoEm: '2026-11-30T12:00:00Z',
  expiraEm: '2026-12-30T12:00:00Z',
  situacao: 'GERADA',
  disponivel: true,
  falha: null,
};
function formulario() {
  const enviar = vi.fn();
  render(<FormularioExtrato referencias={referencias} ocupado={false} enviar={enviar} />);
  return enviar;
}
function ambiente(elemento: React.ReactNode) {
  clienteConsultas.setQueryDefaults(['F014'], { staleTime: Infinity });
  render(
    <QueryClientProvider client={clienteConsultas}>
      <MemoryRouter>
        <NotificacoesProvider>
          <Notificacoes />
          {elemento}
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
describe('F014 — extrato e comprovantes', () => {
  it('datas vazias são enviadas sem inventar período no navegador', async () => {
    const enviar = formulario();
    await userEvent.type(screen.getByLabelText('Conta', { exact: true }), 'conta1');
    await userEvent.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith({ conta: 'conta1', tipos: [], formato: 'PDF' }),
    );
  });
  it('recusa data isolada e janela maior que doze meses', async () => {
    const enviar = formulario();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Conta', { exact: true }), 'conta1');
    fireEvent.change(screen.getByLabelText('Data inicial'), { target: { value: '2026-11-01' } });
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(enviar).not.toHaveBeenCalled();
    fireEvent.change(screen.getByLabelText('Data inicial'), { target: { value: '2025-11-29' } });
    fireEvent.change(screen.getByLabelText('Data final'), { target: { value: '2026-11-30' } });
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    expect(enviar).not.toHaveBeenCalled();
  });
  it('tipos e natureza fazem parte do pedido e datas invertidas são impedidas', async () => {
    const enviar = formulario();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Conta', { exact: true }), 'conta1');
    fireEvent.change(screen.getByLabelText('Data inicial'), { target: { value: '2026-11-01' } });
    fireEvent.change(screen.getByLabelText('Data final'), { target: { value: '2026-11-30' } });
    await u.click(screen.getByRole('checkbox', { name: 'PIX' }));
    await u.selectOptions(screen.getByLabelText('Natureza'), 'DEBITO');
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(
        expect.objectContaining({ tipos: ['PIX'], natureza: 'DEBITO', inicio: '2026-11-01' }),
      ),
    );
    enviar.mockClear();
    fireEvent.change(screen.getByLabelText('Data inicial'), { target: { value: '2026-12-01' } });
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    expect(enviar).not.toHaveBeenCalled();
  });
  it('exportação usa os filtros efetivamente aplicados e não alterações pendentes', async () => {
    clienteConsultas.setQueryData(api.consultaInclusao.queryKey, referencias);
    vi.spyOn(api.documentoApi, 'visualizar').mockResolvedValue(previa);
    const exportar = vi.spyOn(api.documentoApi, 'exportar').mockResolvedValue(gerada);
    vi.spyOn(api, 'baixarArquivo').mockResolvedValue();
    vi.spyOn(clienteConsultas, 'invalidateQueries').mockResolvedValue();
    ambiente(<ExtratoBancario />);
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Conta', { exact: true }), 'conta1');
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));
    expect(await screen.findByText('Pix de exemplo')).toBeInTheDocument();
    expect(screen.getByText(/João.*\*\*\*25/)).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Data inicial'), { target: { value: '2026-10-01' } });
    await u.click(screen.getByRole('button', { name: 'Exportar CSV' }));
    await waitFor(() =>
      expect(exportar).toHaveBeenCalledWith({
        conta: 'conta1',
        inicio: '2026-11-01',
        fim: '2026-11-30',
        tipos: ['PIX'],
        natureza: 'DEBITO',
        formato: 'CSV',
      }),
    );
  });
  it('exibe Boleto no filtro e no extrato e envia o código BOLETO', async () => {
    clienteConsultas.setQueryData(api.consultaInclusao.queryKey, {
      ...referencias,
      tipos: [...referencias.tipos, 'BOLETO'],
    });
    const visualizar = vi.spyOn(api.documentoApi, 'visualizar').mockResolvedValue({
      ...previa,
      filtro: { ...previa.filtro, tipos: ['BOLETO'] },
      lancamentos: previa.lancamentos.map((l) => ({
        ...l,
        tipo: 'BOLETO',
        descricao: 'Pagamento de título',
        contraparte: null,
      })),
    });
    ambiente(<ExtratoBancario />);
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Conta', { exact: true }), 'conta1');
    await u.click(screen.getByRole('checkbox', { name: 'Boleto' }));
    await u.click(screen.getByRole('button', { name: 'Aplicar filtros' }));

    expect(await screen.findByText('Boleto · t1')).toBeInTheDocument();
    expect(screen.getByText(/Filtros aplicados:.*Boleto/)).toBeInTheDocument();
    expect(visualizar.mock.calls.map(([pedido]) => pedido)).toEqual([
      { conta: 'conta1', tipos: ['BOLETO'], formato: 'PDF' },
    ]);
  });
  it('histórico recusa download de arquivo expirado', () => {
    clienteConsultas.setQueryData(api.consultaHistorico().queryKey, {
      resultado: { projecoes: [{ ...gerada, disponivel: false }], total: 1 },
    });
    ambiente(<HistoricoDocumentos />);
    expect(screen.getByText('EXPIRADA')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Baixar arquivo' })).toBeDisabled();
  });
  it('segunda via exige conta e operação e permite CSV', async () => {
    const enviar = vi.fn();
    render(<FormularioSegundaVia formatos={['PDF', 'CSV']} ocupado={false} enviar={enviar} />);
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Emitir segunda via' }));
    expect(enviar).not.toHaveBeenCalled();
    await u.type(screen.getByLabelText('Conta do comprovante'), 'conta1');
    await u.type(screen.getByLabelText('Identificador da transação'), 't1');
    await u.selectOptions(screen.getByLabelText('Formato do comprovante'), 'CSV');
    await u.click(screen.getByRole('button', { name: 'Emitir segunda via' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith({ conta: 'conta1', transacao: 't1', formato: 'CSV' }),
    );
  });
  it('arquivo base64 vira bytes binários sem corrupção', async () => {
    const blob = api.arquivoParaBlob({
      nome: 'teste.pdf',
      tipoConteudo: 'application/pdf',
      conteudoBase64: 'AP8K',
    });
    const resultado = await new Promise<ArrayBuffer>((resolve) => {
      const leitor = new FileReader();
      leitor.onload = () => resolve(leitor.result as ArrayBuffer);
      leitor.readAsArrayBuffer(blob);
    });
    expect(Array.from(new Uint8Array(resultado))).toEqual([0, 255, 10]);
    expect(blob.type).toBe('application/pdf');
  });
  it('preserva centavos grandes e limites de ano bissexto', () => {
    expect(api.reais('999999999999999.99')).toBe('R$ 999.999.999.999.999,99');
    expect(api.haDozeMeses('2024-02-29')).toBe('2023-02-28');
  });
  it('pesquisa usa recurso D5 sem enviar cliente', async () => {
    const fetch = vi
      .fn()
      .mockResolvedValue(new Response('{"resultado":{"projecoes":[],"total":0}}', { status: 200 }));
    vi.stubGlobal('fetch', fetch);
    await clienteConsultas.fetchQuery(api.consultaHistorico(1));
    expect(fetch.mock.calls[0]![0]).toContain('indicePagina=1');
    expect(fetch.mock.calls[0]![0]).not.toContain('cliente=');
  });
});
