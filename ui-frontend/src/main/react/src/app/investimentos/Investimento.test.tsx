import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { FormularioProduto } from './produtoinvestimento/FormularioProduto';
import { descreverRentabilidade } from './produtoinvestimento/produto.api';

describe('F013 — rentabilidade', () => {
  it('descreve os tipos de rentabilidade', () => {
    expect(descreverRentabilidade('PREFIXADO', '12.5000')).toBe('12,5% a.a.');
    expect(descreverRentabilidade('POS_FIXADO_CDI', '110.0000')).toBe('110% do CDI');
    expect(descreverRentabilidade('HIBRIDO_IPCA', '6.0000')).toBe('IPCA + 6% a.a.');
    expect(descreverRentabilidade(null, null)).toBe('Renda variável');
  });
});

describe('F013 — cadastro de produto', () => {
  it('envia ação com código, liquidez diária e sem rentabilidade', async () => {
    const enviar = vi.fn();
    render(<FormularioProduto ocupado={false} enviar={enviar} />);
    await userEvent.type(screen.getByLabelText('Nome'), 'Petrobras PN');
    await userEvent.selectOptions(screen.getByLabelText('Tipo de ativo'), 'ACAO');
    await userEvent.type(screen.getByLabelText('Código de negociação'), 'petr4');
    await userEvent.type(screen.getByLabelText('Aplicação mínima (R$)'), '10');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith({
        nome: 'Petrobras PN',
        tipoAtivo: 'ACAO',
        rentabilidade: null,
        liquidez: 'DIARIA',
        carenciaDias: 0,
        aplicacaoMinima: { valor: '10.00', moeda: 'BRL' },
        codigoNegociacao: 'PETR4',
        disponivel: true,
      }),
    );
  });

  it('fundo é sempre pós-fixado em percentual do CDI', async () => {
    const enviar = vi.fn();
    render(<FormularioProduto ocupado={false} enviar={enviar} />);
    await userEvent.type(screen.getByLabelText('Nome'), 'Fundo DI');
    await userEvent.selectOptions(screen.getByLabelText('Tipo de ativo'), 'FUNDO');
    await userEvent.type(screen.getByLabelText('Taxa (%)'), '98,5');
    await userEvent.type(screen.getByLabelText('Aplicação mínima (R$)'), '100');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() =>
      expect(enviar).toHaveBeenCalledWith(
        expect.objectContaining({
          rentabilidade: { tipo: 'POS_FIXADO_CDI', taxa: '98.5' },
        }),
      ),
    );
  });
});
