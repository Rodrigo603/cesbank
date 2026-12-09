import { render, screen, fireEvent } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import userEvent from '@testing-library/user-event';
import { clienteConsultas } from '../../../d5';
import { RevisaoCadastro } from './RevisaoCadastro';

describe('Revisão documental de F5', () => {
  afterEach(() => {
    clienteConsultas.clear();
    vi.unstubAllGlobals();
  });
  it('envia a decisão e sua evidência ao backend sem aprovar documentos por padrão', async () => {
    clienteConsultas.setQueryData(
      ['F5', 'revisao'],
      [{ identificador: '1', nome: 'Lua', cpf: '52998224725', documentos: [] }],
    );
    const api = vi.fn(async (_url: string, opcoes?: RequestInit) =>
      opcoes?.method === 'POST' ? Response.json({ situacao: 'RECUSADA' }) : Response.json([]),
    );
    vi.stubGlobal('fetch', api);
    render(
      <QueryClientProvider client={clienteConsultas}>
        <RevisaoCadastro />
      </QueryClientProvider>,
    );
    fireEvent.change(screen.getByLabelText('Solicitação'), { target: { value: '1' } });
    expect(screen.getByRole('checkbox')).not.toBeChecked();
    fireEvent.change(screen.getByLabelText('Justificativa e fonte da verificação'), {
      target: { value: 'Documento não corresponde ao CPF na conferência.' },
    });
    await userEvent.click(screen.getByRole('button', { name: 'Registrar revisão e analisar' }));
    expect(await screen.findByRole('status')).toHaveTextContent('RECUSADA');
    expect(api).toHaveBeenCalledWith(
      '/backend/cadastro/solicitacao-abertura-conta/1/revisar',
      expect.objectContaining({
        method: 'POST',
        body: expect.stringContaining('"documentosCompativeis":false'),
      }),
    );
  });
});
