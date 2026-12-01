import { fireEvent, render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { NotificacoesProvider } from '../../../d5';
import { formatarCiclo, vencimentoDoCiclo } from '../formatacao';
import { CompraCartao } from './CompraCartao';
import { consultaCompra, consultaCompras, dinheiroEnvio } from './compra-cartao.api';

describe('F011 — compras no cartão', () => {
  afterEach(() => clienteConsultas.clear());

  it('converte valores digitados com vírgula e mostra o ciclo pelo mês de fechamento', () => {
    expect(dinheiroEnvio('1.234,56')).toBe('1234.56');
    expect(dinheiroEnvio('600.00')).toBe('600.00');
    expect(formatarCiclo('2026-12')).toBe('dez/2026');
    expect(vencimentoDoCiclo('2026-12')).toBe('10/01/2027');
  });

  it('mostra o limite comprometido e as compras com as parcelas', () => {
    clienteConsultas.setQueryData(consultaCompra.queryKey, {
      cartoes: [
        {
          identificador: '5f0c2a1e-7b3d-4c8e-9a6f-2d1b0e4c3a50',
          conta: '0001-0007654321',
          situacao: 'ATIVO',
          validade: '2031-12',
          limiteTotal: 20000,
          limiteUtilizado: 600,
          limiteDisponivel: 19400,
        },
      ],
      hoje: '2026-11-30',
      cicloAtual: '2026-12',
      dataFechamento: '2026-12-25',
      dataVencimento: '2027-01-10',
      quantidadeMaximaParcelas: 12,
      tetoAproximacaoSemSenha: 200,
    });
    clienteConsultas.setQueryData(consultaCompras.queryKey, {
      resultado: {
        total: 1,
        projecoes: [
          {
            identificador: '1',
            cartaoCredito: '5f0c2a1e-7b3d-4c8e-9a6f-2d1b0e4c3a50',
            estabelecimento: 'Loja Exemplo',
            valor: 600,
            taxaMensal: 0,
            canal: 'PRESENCIAL',
            dataCompra: '2026-11-30',
            total: 600,
            quantidadeParcelas: 3,
            contestacao: null,
            parcelas: [
              {
                numero: 1,
                quantidade: 3,
                valor: 200,
                principal: 200,
                encargos: 0,
                ciclo: '2026-12',
                antecipada: false,
                antecipadaEm: null,
              },
              {
                numero: 2,
                quantidade: 3,
                valor: 200,
                principal: 200,
                encargos: 0,
                ciclo: '2027-01',
                antecipada: false,
                antecipadaEm: null,
              },
              {
                numero: 3,
                quantidade: 3,
                valor: 200,
                principal: 200,
                encargos: 0,
                ciclo: '2027-02',
                antecipada: true,
                antecipadaEm: '2026-11-30',
              },
            ],
          },
        ],
      },
    });

    render(
      <QueryClientProvider client={clienteConsultas}>
        <MemoryRouter>
          <NotificacoesProvider>
            <CompraCartao />
          </NotificacoesProvider>
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole('heading', { name: 'Compras no cartão' })).toBeInTheDocument();
    expect(screen.getByText(/19\.400,00/)).toBeInTheDocument();
    expect(screen.getByText(/^3x de R\$\s200,00$/)).toBeInTheDocument();
    expect(screen.getByText('dez/2026 a fev/2027')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Confirmar compra/ })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'dez/2026 a fev/2027' }));
    expect(screen.getAllByRole('button', { name: /^Antecipar por R\$\s200,00$/ })).toHaveLength(2);
    expect(screen.getByText('Antecipada em 30/11/2026')).toBeInTheDocument();
  });
});
