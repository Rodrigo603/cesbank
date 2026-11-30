import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Route, Routes } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { DetalheContratoEmprestimo } from './DetalheContratoEmprestimo';
import { consultaContrato } from './emprestimo.api';
describe('F9 — contrato', () => {
  afterEach(() => clienteConsultas.clear());
  it('mostra atraso e cronograma sem controles bancários de demonstração', () => {
    clienteConsultas.setQueryData(consultaContrato('1').queryKey, {
      identificador: '1',
      situacao: 'EM_ATRASO',
      conta: 'conta1',
      valor: '1000.00',
      saldoPrincipal: '900.00',
      parcelas: [
        {
          numero: 1,
          vencimento: '2026-11-28',
          valor: '100.00',
          juros: '10.00',
          amortizacao: '90.00',
          situacao: 'EM_ATRASO',
        },
      ],
      historico: [],
    });
    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter initialEntries={['/contratos/1']}>
          <Routes>
            <Route path="/contratos/:identificador" element={<DetalheContratoEmprestimo />} />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    );
    expect(screen.getByRole('heading', { name: 'Contrato 1' })).toBeInTheDocument();
    expect(screen.getAllByText('Em atraso').length).toBeGreaterThan(0);
    expect(screen.getByRole('columnheader', { name: 'Amortização' })).toBeInTheDocument();
    expect(screen.queryByText('Forçar débito')).not.toBeInTheDocument();
  });
});
