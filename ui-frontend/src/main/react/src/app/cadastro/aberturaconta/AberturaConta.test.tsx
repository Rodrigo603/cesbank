import { render, screen, fireEvent, within } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import userEvent from '@testing-library/user-event';
import { clienteConsultas } from '../../../d5';
import { AberturaConta } from './AberturaConta';
import { consultaReferencias } from './abertura-conta.api';
describe('F5 — abertura', () => {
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
    await userEvent.click(
      within(screen.getByRole('group', { name: 'Telefone 2' })).getByRole('button', {
        name: 'Remover contato',
      }),
    );
    expect(screen.queryByRole('group', { name: 'Telefone 3' })).not.toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Telefone 2' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 2' })).toBeInTheDocument();
    await userEvent.click(
      within(screen.getByRole('group', { name: 'E-mail 2' })).getByRole('button', {
        name: 'Remover contato',
      }),
    );
    expect(screen.queryByRole('group', { name: 'E-mail 2' })).not.toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'E-mail 1' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Telefone 2' })).toBeInTheDocument();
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
  it('reutiliza o CPF dos dados pessoais nos documentos sem pedir nova digitação', async () => {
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
    await userEvent.upload(
      screen.getByLabelText('Anexo de RG'),
      new File(['documento de teste'], 'rg.pdf', { type: 'application/pdf' }),
    );
    await screen.findByText('rg.pdf');
    preencher('Número do documento', '123');
    preencher('Validade do documento', '2030-01-01');
    expect(screen.queryByLabelText('CPF constante no documento')).not.toBeInTheDocument();
    await continuar();
    expect(await screen.findByRole('heading', { name: 'Termos e revisão' })).toBeInTheDocument();
    expect(
      screen.queryByText('Revise os campos obrigatórios e os dois consentimentos.'),
    ).not.toBeInTheDocument();
    for (let i = 0; i < 4; i++) {
      await userEvent.click(screen.getByRole('button', { name: /^Voltar$/ }));
    }
    preencher('CPF sem pontuação', '11144477735');
    for (let i = 0; i < 4; i++) await continuar();
    const requisicoes = vi
      .spyOn(globalThis, 'fetch')
      .mockImplementation(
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
    expect(corpo.cpf).toBe('11144477735');
    expect(corpo.documentos).toEqual([
      expect.objectContaining({ cpf: '11144477735', numero: '123', nomeArquivo: 'rg.pdf' }),
    ]);
  });
});
