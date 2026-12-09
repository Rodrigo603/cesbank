import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { SimulacaoEmprestimo } from './SimulacaoEmprestimo';
import { consultaPolitica, reais, primeiroVencimentoMinimo } from './emprestimo.api';
describe('F9 — simulação', () => {
  it('calcula carência pela data de São Paulo na virada do dia UTC', () => {
    expect(primeiroVencimentoMinimo(30, new Date('2026-12-09T02:30:00Z'))).toBe('2027-01-07');
    expect(primeiroVencimentoMinimo(30, new Date('2026-12-09T03:00:00Z'))).toBe('2027-01-08');
  });
  it('preserva centavos ao exibir valores grandes do contrato', () => {
    expect(reais('999999999999999.99')).toBe('R$\u00a0999.999.999.999.999,99');
  });
  afterEach(() => clienteConsultas.clear());
  it('mostra condições fornecidas pelo backend sem inventar taxa', () => {
    clienteConsultas.setQueryData(consultaPolitica.queryKey, {
      valorMinimo: '100.00',
      valorMaximo: '50000.00',
      mesesMinimos: 3,
      mesesMaximos: 48,
      jurosMensais: '0.01',
      comprometimentoMaximo: '0.30',
      validadeMinutos: 30,
      carenciaDias: 30,
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <SimulacaoEmprestimo />
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(screen.getByRole('heading', { name: 'Contratar empréstimo' })).toBeInTheDocument();
    expect(screen.getByText('1,00% a.m.')).toBeInTheDocument();
    expect(screen.getByLabelText('Prazo em meses')).toHaveAttribute('min', '3');
    expect(screen.queryByRole('button', { name: 'Confirmar contratação' })).not.toBeInTheDocument();
  });
});
