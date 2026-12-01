import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ErroHttp } from '../../../d5';
import { FormularioTransferencia } from './FormularioTransferencia';
import type { Inclusao } from './transferencia.api';
import { formatarValor, normalizarValor, transferenciaRejeitada } from './transferencia.api';

const referencias: Inclusao = {
  contas: {
    projecoes: [
      {
        identificador: '1',
        instituicao: '12345678',
        agencia: '0001',
        numero: '0001234567',
        tipoConta: 'CACC',
        ativa: true,
        moeda: 'BRL',
        saldo: '5000.00',
        bloqueado: '0.00',
        saldoDisponivel: '5000.00',
        limiteDiario: '20000.00',
        limitePorTransacao: '10000.00',
        limiteNoturno: '1000.00',
      },
    ],
    total: 1,
  },
  tiposChave: ['CPF', 'CNPJ', 'PHONE', 'EMAIL', 'EVP'],
  formas: ['CHAVE_PIX', 'DADOS_BANCARIOS'],
  tetos: { diario: '20000.00', porTransacao: '10000.00', noturno: '1000.00' },
};

describe('F002 — valores exatos (RN013)', () => {
  it('normaliza texto sem ponto flutuante', () => {
    expect(normalizarValor('150')).toBe('150.00');
    expect(normalizarValor('150,5')).toBe('150.50');
    expect(normalizarValor('0010.01')).toBe('10.01');
    expect(normalizarValor('10.001')).toBeNull();
    expect(normalizarValor('-1')).toBeNull();
  });
  it('formata em reais', () => {
    expect(formatarValor('1500.00')).toBe('R$ 1.500,00');
    expect(formatarValor('10000000.10')).toBe('R$ 10.000.000,10');
  });
  it('reconhece a rejeição registrada (422)', () => {
    const erro = new ErroHttp(422, { identificador: 'E1', situacao: 'REJEITADA' });
    expect(transferenciaRejeitada(erro)).toEqual({ identificador: 'E1', situacao: 'REJEITADA' });
    expect(transferenciaRejeitada(new ErroHttp(409, {}))).toBeNull();
  });
});

describe('F002 — formulário de transferência', () => {
  it('envia destino por chave Pix e valor normalizado', async () => {
    const avancar = vi.fn();
    render(<FormularioTransferencia referencias={referencias} ocupado={false} avancar={avancar} />);
    await userEvent.selectOptions(screen.getByLabelText('Tipo de chave'), 'EMAIL');
    await userEvent.type(screen.getByLabelText('Chave Pix'), ' maria@exemplo.com ');
    await userEvent.type(screen.getByLabelText('Valor (R$)'), '150,5');
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    await waitFor(() =>
      expect(avancar).toHaveBeenCalledWith({
        contaOrigem: '1',
        valor: '150.50',
        destino: { forma: 'CHAVE_PIX', tipoChave: 'EMAIL', chave: 'maria@exemplo.com' },
      }),
    );
  });
  it('recusa valor zero', async () => {
    const avancar = vi.fn();
    render(<FormularioTransferencia referencias={referencias} ocupado={false} avancar={avancar} />);
    await userEvent.type(screen.getByLabelText('Chave Pix'), '12345678901');
    await userEvent.type(screen.getByLabelText('Valor (R$)'), '0');
    await userEvent.click(screen.getByRole('button', { name: 'Continuar' }));
    expect(await screen.findByText('O valor deve ser maior que zero')).toBeInTheDocument();
    expect(avancar).not.toHaveBeenCalled();
  });
});
