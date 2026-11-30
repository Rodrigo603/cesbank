import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { SimulacaoEmprestimo } from './SimulacaoEmprestimo';
import { consultaPolitica, reais } from './emprestimo.api';
describe('F9 — simulação', () => {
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
