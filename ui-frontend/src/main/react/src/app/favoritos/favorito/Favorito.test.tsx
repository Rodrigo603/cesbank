import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas, NotificacoesProvider } from '../../../d5';
import { Notificacoes } from '../../../d5/bootstrap/Notificacoes';
import { FormularioFavorito } from './FormularioFavorito';
import { ListaFavoritos } from './ListaFavoritos';
import { favoritoApi, consultaFavoritos, consultaInclusao, tiposChave } from './favorito.api';
import type { ItemFavorito } from './favorito.api';

const referencias = { tipos: ['PIX', 'CONTA'] as ('PIX' | 'CONTA')[], tiposChave };
const item: ItemFavorito = {
  identificador: '1',
  apelido: 'João',
  tipo: 'PIX',
  tipoChave: 'EMAIL',
  chave: 'joao@exemplo.com',
  agencia: null,
  conta: null,
  nomeTitular: 'João da Silva',
  invalido: false,
};
function formulario() {
  const enviar = vi.fn();
  render(<FormularioFavorito referencias={referencias} ocupado={false} enviar={enviar} />);
  return enviar;
}
function lista(itens: ItemFavorito[]) {
  clienteConsultas.setQueryDefaults(['F008'], { staleTime: Infinity });
  clienteConsultas.setQueryData(consultaInclusao.queryKey, referencias);
  clienteConsultas.setQueryData(consultaFavoritos().queryKey, {
    resultado: { projecoes: itens, total: itens.length },
  });
  render(
    <QueryClientProvider client={clienteConsultas}>
      <MemoryRouter>
        <NotificacoesProvider>
          <Notificacoes />
          <ListaFavoritos />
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
describe('F008 — favoritos', () => {
  it('mantém lista e cadastro juntos e cadastra sem sair da tela', async () => {
    const cadastrar = vi.spyOn(favoritoApi, 'cadastrar').mockResolvedValue({ identificador: '2' });
    lista([item]);
    vi.stubGlobal(
      'fetch',
      vi.fn(
        async (url: string) =>
          new Response(
            JSON.stringify(
              String(url).endsWith('/inclusao')
                ? referencias
                : { resultado: { projecoes: [item], total: 1 } },
            ),
            { headers: { 'Content-Type': 'application/json' } },
          ),
      ),
    );
    expect(screen.getByRole('heading', { name: 'Meus favoritos (1)' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Novo favorito' })).toBeInTheDocument();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Apelido'), 'Ana');
    await u.selectOptions(screen.getByLabelText('Tipo de chave'), 'EMAIL');
    await u.type(screen.getByLabelText('Valor da chave'), 'ana@exemplo.com');
    await u.click(screen.getByRole('button', { name: 'Cadastrar favorito' }));
    await waitFor(() =>
      expect(cadastrar).toHaveBeenCalledWith(
        { apelido: 'Ana', destino: { tipo: 'PIX', tipoChave: 'EMAIL', chave: 'ana@exemplo.com' } },
        expect.anything(),
      ),
    );
    await waitFor(() => expect(screen.getByLabelText('Apelido')).toHaveValue(''));
    expect(screen.getByRole('heading', { name: 'Meus favoritos (1)' })).toBeInTheDocument();
  });

  it('cadastra Pix sem campos bancários ocultos nem cliente do navegador', async () => {
    const enviar = formulario();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Apelido'), ' João ');
    await u.selectOptions(screen.getByLabelText('Tipo de chave'), 'EMAIL');
    await u.type(screen.getByLabelText('Valor da chave'), 'joao@exemplo.com');
    await u.click(screen.getByRole('button', { name: 'Cadastrar favorito' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith({
        apelido: 'João',
        destino: { tipo: 'PIX', tipoChave: 'EMAIL', chave: 'joao@exemplo.com' },
      }),
    );
  });
  it('preserva zeros dos dados bancários e omite Pix após trocar o tipo', async () => {
    const enviar = formulario();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Apelido'), 'Ana');
    await u.type(screen.getByLabelText('Valor da chave'), 'chave-antiga');
    await u.selectOptions(screen.getByLabelText('Tipo de destino'), 'CONTA');
    await u.type(screen.getByLabelText('Instituição'), '123');
    await u.type(screen.getByLabelText('Agência'), '0001');
    await u.type(screen.getByLabelText('Conta', { exact: true }), '00023-4');
    await u.type(screen.getByLabelText('Documento do titular'), 'documento');
    await u.click(screen.getByRole('button', { name: 'Cadastrar favorito' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith({
        apelido: 'Ana',
        destino: {
          tipo: 'CONTA',
          instituicao: '123',
          agencia: '0001',
          conta: '00023-4',
          documento: 'documento',
        },
      }),
    );
  });
  it('recusa apelido vazio e destino bancário incompleto', async () => {
    const enviar = formulario();
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Apelido'), '   ');
    await u.selectOptions(screen.getByLabelText('Tipo de destino'), 'CONTA');
    await u.click(screen.getByRole('button', { name: 'Cadastrar favorito' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(enviar).not.toHaveBeenCalled();
  });
  it('edição carrega os dados vigentes sem expor estado para alteração', () => {
    render(
      <FormularioFavorito
        referencias={referencias}
        existente={{
          apelido: 'João',
          destino: { tipo: 'PIX', tipoChave: 'EMAIL', chave: 'joao@exemplo.com' },
        }}
        ocupado={false}
        enviar={vi.fn()}
      />,
    );
    expect(screen.getByDisplayValue('joao@exemplo.com')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Salvar alteração' })).toBeInTheDocument();
    expect(screen.queryByLabelText('Cliente')).not.toBeInTheDocument();
  });
  it('exibe titular resolvido e exige confirmação antes de remover', async () => {
    lista([item]);
    const remover = vi.spyOn(favoritoApi, 'remover').mockResolvedValue();
    vi.spyOn(clienteConsultas, 'invalidateQueries').mockResolvedValue();
    expect(screen.getByText(/João da Silva/)).toBeInTheDocument();
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Remover' }));
    expect(remover).not.toHaveBeenCalled();
    await u.click(screen.getByRole('button', { name: 'Confirmar remoção' }));
    await waitFor(() => expect(remover).toHaveBeenCalledWith('1'));
  });
  it('revalida inválido explicitamente e informa quando o destino continua inexistente', async () => {
    lista([{ ...item, invalido: true }]);
    const revalidar = vi.spyOn(favoritoApi, 'revalidar').mockResolvedValue({ invalido: true });
    vi.spyOn(clienteConsultas, 'invalidateQueries').mockResolvedValue();
    expect(screen.getByText('Inválido — requer revalidação')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Revalidar destino' }));
    await waitFor(() => expect(revalidar).toHaveBeenCalledWith('1'));
    expect(
      await screen.findByText('Destino inexistente. O favorito continua inválido.'),
    ).toBeInTheDocument();
  });
  it('pesquisa consome recurso D5 e usa o cliente somente do servidor', async () => {
    const fetch = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ resultado: { projecoes: [item], total: 1 } }), {
        status: 200,
      }),
    );
    vi.stubGlobal('fetch', fetch);
    const r = await clienteConsultas.fetchQuery(consultaFavoritos(2));
    expect(r.resultado.projecoes).toEqual([item]);
    expect(fetch.mock.calls[0]![0]).toContain('indicePagina=2');
    expect(fetch.mock.calls[0]![0]).not.toContain('cliente=');
  });
  it('API envia apenas pedido ao comando de cadastro', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response('{"identificador":"1"}', { status: 200 }));
    vi.stubGlobal('fetch', fetch);
    await favoritoApi.cadastrar({
      apelido: 'João',
      destino: { tipo: 'PIX', tipoChave: 'EMAIL', chave: 'joao@exemplo.com' },
    });
    expect(fetch.mock.calls[0]![0]).toContain('/cadastrar');
    const opcoes = fetch.mock.calls[0]![1] as RequestInit;
    expect(opcoes.method).toBe('POST');
    expect(JSON.parse(opcoes.body as string)).not.toHaveProperty('cliente');
  });
});
