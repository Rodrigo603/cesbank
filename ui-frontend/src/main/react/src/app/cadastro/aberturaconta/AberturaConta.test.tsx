import { render, screen, fireEvent, within } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import userEvent from '@testing-library/user-event';
import { clienteConsultas } from '../../../d5';
import { AberturaConta } from './AberturaConta';
import { consultaReferencias, consultaInformacoes } from './abertura-conta.api';
describe('F5 — abertura', () => {
  beforeEach(() => {
    clienteConsultas.setQueryData(consultaInformacoes.queryKey, {
      versaoTermos: '2026.1',
      termosUso: 'Texto dos termos para leitura.',
      versaoPrivacidade: '2026.1',
      privacidade: 'Texto de privacidade para leitura.',
      subtiposDisponiveis: ['INDIVIDUAL'],
      avisoSubtipos: 'Contas conjuntas ainda não estão disponíveis.',
    });
  });
  afterEach(() => {
    clienteConsultas.clear();
    vi.restoreAllMocks();
  });
  it('numera telefones e e-mails separadamente ao adicionar e remover contatos', async () => {
    clienteConsultas.setQueryData(consultaReferencias.queryKey, {
      documentosObrigatorios: ['RG'],
      ocupacoes: [{ codigo: '123', descricao: 'Analista de sistemas' }],
      versaoTermos: '2026.1',
      versaoPrivacidade: '2026.1',
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <AberturaConta />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    fireEvent.change(screen.getByLabelText('Nome civil'), { target: { value: 'Maria Silva' } });
    fireEvent.change(screen.getByLabelText('CPF sem pontuação'), {
      target: { value: '52998224725' },
    });
    fireEvent.change(screen.getByLabelText('Data de nascimento'), {
      target: { value: '1990-01-01' },
    });
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(screen.getByRole('group', { name: 'Telefone 1' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 1' })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar telefone' }));
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar e-mail' }));
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar telefone' }));
    expect(screen.getByRole('group', { name: 'Telefone 3' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 2' })).toBeInTheDocument();
    fireEvent.change(
      within(screen.getByRole('group', { name: 'Telefone 3' })).getByLabelText(
        'Número do telefone',
      ),
      { target: { value: '988887777' } },
    );
    fireEvent.change(
      within(screen.getByRole('group', { name: 'E-mail 2' })).getByLabelText('Endereço de e-mail'),
      { target: { value: 'outro@example.com' } },
    );
    await userEvent.click(
      within(screen.getByRole('group', { name: 'Telefone 2' })).getByRole('button', {
        name: 'Remover contato',
      }),
    );
    expect(screen.queryByRole('group', { name: 'Telefone 3' })).not.toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Telefone 2' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 2' })).toBeInTheDocument();
    expect(
      within(screen.getByRole('group', { name: 'Telefone 2' })).getByLabelText(
        'Número do telefone',
      ),
    ).toHaveValue('988887777');
    expect(
      within(screen.getByRole('group', { name: 'E-mail 2' })).getByLabelText('Endereço de e-mail'),
    ).toHaveValue('outro@example.com');
    await userEvent.click(
      within(screen.getByRole('group', { name: 'E-mail 2' })).getByRole('button', {
        name: 'Remover contato',
      }),
    );
    expect(screen.queryByRole('group', { name: 'E-mail 2' })).not.toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 1' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Telefone 2' })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar e-mail' }));
    await userEvent.click(screen.getByRole('button', { name: 'Adicionar telefone' }));
    expect(screen.getByRole('group', { name: 'E-mail 2' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Telefone 3' })).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'E-mail 3' })).not.toBeInTheDocument();
  });
  it('exibe as cinco etapas e impede avançar sem dados pessoais', async () => {
    clienteConsultas.setQueryData(consultaReferencias.queryKey, {
      documentosObrigatorios: ['RG'],
      ocupacoes: [{ codigo: '123', descricao: 'Analista de sistemas' }],
      versaoTermos: '2026.1',
      versaoPrivacidade: '2026.1',
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <AberturaConta />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(screen.getByRole('heading', { name: 'Abrir conta' })).toBeInTheDocument();
    expect(screen.getByText('Termos e revisão')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(
      await screen.findByText('Preencha corretamente os campos desta etapa.'),
    ).toBeInTheDocument();
    expect(screen.getByLabelText('Nome civil')).toBeInTheDocument();
  });
  it('exibe Rua e permite avançar sem solicitar código IBGE ao cliente', async () => {
    clienteConsultas.setQueryData(consultaReferencias.queryKey, {
      documentosObrigatorios: ['RG'],
      ocupacoes: [{ codigo: '123', descricao: 'Analista de sistemas' }],
      versaoTermos: '2026.1',
      versaoPrivacidade: '2026.1',
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <AberturaConta />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    const preencher = (nome: string, valor: string) =>
      fireEvent.change(screen.getByLabelText(nome), { target: { value: valor } });
    preencher('Nome civil', 'Maria Silva');
    preencher('CPF sem pontuação', '52998224725');
    preencher('Data de nascimento', '1990-01-01');
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(screen.getByRole('textbox', { name: 'Rua' })).toBeInTheDocument();
    expect(screen.queryByLabelText(/Logradouro/i)).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/IBGE/i)).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Preencha corretamente');
    preencher('CEP', '50000000');
    preencher('Rua', 'Rua A');
    preencher('Bairro', 'Centro');
    preencher('Município', 'Recife');
    preencher('Unidade da Federação', 'PE');
    preencher('DDD', '81');
    preencher('Número do telefone', '999998888');
    preencher('Endereço de e-mail', 'maria@example.com');
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(screen.getByRole('heading', { name: 'Qualificação e conta' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Conjunta simples' })).toBeDisabled();
    expect(screen.getByRole('option', { name: 'Conjunta solidária' })).toBeDisabled();
    expect(screen.getByText('Contas conjuntas ainda não estão disponíveis.')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
  it.each(['52998224725', '11144477735'])(
    'reutiliza o CPF cadastral atual %s em todos os anexos, sem nova digitação',
    async (cpfFinal) => {
      clienteConsultas.setQueryData(consultaReferencias.queryKey, {
        documentosObrigatorios: ['RG', 'CNH'],
        ocupacoes: [{ codigo: '123', descricao: 'Analista de sistemas' }],
        versaoTermos: '2026.1',
        versaoPrivacidade: '2026.1',
      });
      render(
        <QueryClientProvider client={clienteConsultas}>
          <MemoryRouter>
            <AberturaConta />
          </MemoryRouter>
        </QueryClientProvider>,
      );
      const preencher = (nome: string, valor: string) =>
        fireEvent.change(screen.getByLabelText(nome), { target: { value: valor } });
      const continuar = () => userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
      preencher('Nome civil', 'Maria Silva');
      preencher('CPF sem pontuação', '52998224725');
      preencher('Data de nascimento', '1990-01-01');
      await continuar();
      expect(screen.queryByLabelText(/Código IBGE/i)).not.toBeInTheDocument();
      preencher('CEP', '50000000');
      preencher('Rua', 'Rua A');
      preencher('Bairro', 'Centro');
      preencher('Município', 'Recife');
      preencher('Unidade da Federação', 'PE');
      preencher('DDD', '81');
      preencher('Número do telefone', '999998888');
      preencher('Endereço de e-mail', 'maria@example.com');
      await continuar();
      preencher('Ocupação', '123');
      preencher('Renda informada (R$)', '3000.00');
      preencher('Data de referência da renda', '2026-11-01');
      await continuar();
      expect(screen.queryByLabelText(/CPF/i)).not.toBeInTheDocument();
      for (const [indice, tipo] of ['RG', 'CNH'].entries()) {
        const documento = within(screen.getByRole('group', { name: tipo }));
        await userEvent.upload(
          documento.getByLabelText(`Anexo de ${tipo}`),
          new File(['anexo fictício'], `${tipo}.pdf`, { type: 'application/pdf' }),
        );
        await documento.findByText(`${tipo}.pdf`);
        fireEvent.change(documento.getByLabelText('Número do documento'), {
          target: { value: String(indice + 1) },
        });
        fireEvent.change(documento.getByLabelText('Validade do documento'), {
          target: { value: '2030-01-01' },
        });
      }
      await continuar();
      expect(await screen.findByRole('heading', { name: 'Termos e revisão' })).toBeInTheDocument();
      expect(screen.getByText('Texto dos termos para leitura.')).toBeInTheDocument();
      expect(screen.getByText('Texto de privacidade para leitura.')).toBeInTheDocument();
      expect(
        screen.queryByText('Revise os campos obrigatórios e os dois consentimentos.'),
      ).not.toBeInTheDocument();
      for (let i = 0; i < 4; i++) {
        await userEvent.click(screen.getByRole('button', { name: /^Voltar$/ }));
      }
      preencher('CPF sem pontuação', cpfFinal);
      for (let i = 0; i < 4; i++) await continuar();
      const requisicoes = vi.spyOn(globalThis, 'fetch').mockImplementation(
        async (_url, opcoes) =>
          new Response(
            JSON.stringify(
              opcoes?.method === 'POST'
                ? {
                    identificador: '1',
                    requisicao: 'teste',
                    situacao: 'CONTA_CONFIRMADA',
                    nomeExibido: 'Maria Silva',
                    conta: 'conta-teste',
                  }
                : clienteConsultas.getQueryData(consultaReferencias.queryKey),
            ),
            { status: 200 },
          ),
      );
      await userEvent.click(screen.getByLabelText(/Aceito os termos de uso/));
      await userEvent.click(screen.getByLabelText(/Aceito a política de privacidade/));
      await userEvent.click(screen.getByRole('button', { name: 'Enviar cadastro para análise' }));
      expect(await screen.findByText('A criação da sua conta foi confirmada.')).toBeInTheDocument();
      const envio = requisicoes.mock.calls.find(([, opcoes]) => opcoes?.method === 'POST');
      expect(envio).toBeDefined();
      const corpo = JSON.parse(String(envio![1]?.body));
      expect(envio?.[0]).toBe('/backend/cadastro/solicitacao-abertura-conta/incluir');
      expect(corpo.endereco).toEqual({
        logradouro: 'Rua A',
        bairro: 'Centro',
        municipio: 'Recife',
        uf: 'PE',
        cep: '50000000',
      });
      expect(corpo.endereco).not.toHaveProperty('codigoIbge');
      expect(corpo.cpf).toBe(cpfFinal);
      expect(corpo.documentos).toEqual([
        expect.objectContaining({ tipo: 'RG', cpf: cpfFinal, numero: '1', nomeArquivo: 'RG.pdf' }),
        expect.objectContaining({
          tipo: 'CNH',
          cpf: cpfFinal,
          numero: '2',
          nomeArquivo: 'CNH.pdf',
        }),
      ]);
    },
  );
});
