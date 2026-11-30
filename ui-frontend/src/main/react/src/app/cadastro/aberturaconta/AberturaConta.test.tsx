import { render, screen, fireEvent } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import userEvent from '@testing-library/user-event';
import { clienteConsultas } from '../../../d5';
import { AberturaConta } from './AberturaConta';
import { consultaReferencias } from './abertura-conta.api';
describe('F5 — abertura', () => {
  afterEach(() => clienteConsultas.clear());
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
  it('chega à revisão sem tentar enviar antes dos consentimentos', async () => {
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
    preencher('CPF constante no documento', '52998224725');
    await continuar();
    expect(await screen.findByRole('heading', { name: 'Termos e revisão' })).toBeInTheDocument();
    expect(
      screen.queryByText('Revise os campos obrigatórios e os dois consentimentos.'),
    ).not.toBeInTheDocument();
  });
});
