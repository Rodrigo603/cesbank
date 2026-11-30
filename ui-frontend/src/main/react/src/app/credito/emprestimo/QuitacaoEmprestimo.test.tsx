import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { clienteConsultas } from '../../../d5';
import { QuitacaoEmprestimo } from './QuitacaoEmprestimo';
describe('F9 — quitação', () => {
  it('exige cálculo antes de confirmar e oferece duas modalidades parciais', () => {
    render(
      <QueryClientProvider client={clienteConsultas}>
        <QuitacaoEmprestimo identificador="1" aoFechar={() => {}} aoConcluir={() => {}} />
      </QueryClientProvider>,
    );
    expect(screen.getByLabelText('Modalidade')).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Reduzir valor das parcelas' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Reduzir prazo' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Confirmar quitação' })).not.toBeInTheDocument();
  });
});
