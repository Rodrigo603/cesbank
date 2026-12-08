import { Link } from 'react-router';
import { useAutenticacao } from '../../d5';
import type { IAgregadoAutorizacoes } from '../../d5/autenticacao';
import { Icone, type NomeIcone } from '../Icone';

interface Atalho {
  para: string;
  icone: NomeIcone;
  texto: string;
}

export function Inicio() {
  const { usuario, autorizacoesDe } = useAutenticacao();
  const contestacao = autorizacoesDe<IAgregadoAutorizacoes & { abrir: boolean }>('contestacao');

  const atalhos: Atalho[] = [
    {
      para: '/operacoesbancarias/transferencia/inclusao',
      icone: 'transferencia',
      texto: 'Transferir',
    },
    { para: '/operacoesbancarias/conta-bancaria/pesquisa', icone: 'conta', texto: 'Minhas contas' },
    { para: '/investimentos/aplicacao/pesquisa', icone: 'investimento', texto: 'Investir' },
    ...(autorizacoesDe('compraCartao')?.buscar
      ? [{ para: '/cartoes/compra-cartao/compra', icone: 'cartao' as const, texto: 'Cartão' }]
      : []),
    ...(autorizacoesDe('fatura')?.buscar
      ? [{ para: '/cartoes/fatura/faturas', icone: 'fatura' as const, texto: 'Faturas' }]
      : []),
    ...(contestacao?.abrir
      ? [
          {
            para: '/contestacoes/contestacao/contestacoes',
            icone: 'contestacao' as const,
            texto: 'Contestar',
          },
        ]
      : []),
  ];

  return (
    <>
      <section className="cb-boasvindas">
        <h1>Olá, {usuario}</h1>
        <p>O que você quer fazer hoje?</p>
      </section>
      <div className="cb-inicio">
        <ul className="cb-atalhos">
          {atalhos.map((atalho) => (
            <li key={atalho.para}>
              <Link className="cb-atalho" to={atalho.para}>
                <span className="cb-atalho-icone">
                  <Icone nome={atalho.icone} tamanho={26} />
                </span>
                {atalho.texto}
              </Link>
            </li>
          ))}
        </ul>
        <h2>Sua conta</h2>
        <ul className="cb-resumo">
          <li>
            <Link to="/operacoesbancarias/transferencia/pesquisa">
              <strong>Transferências</strong>
              <span>Acompanhe o que você enviou e baixe os comprovantes.</span>
            </Link>
          </li>
          <li>
            <Link to="/operacoesbancarias/conta-bancaria/pesquisa">
              <strong>Saldos e limites</strong>
              <span>Veja o saldo disponível e ajuste os limites de cada conta.</span>
            </Link>
          </li>
          <li>
            <Link to="/investimentos/aplicacao/pesquisa">
              <strong>Investimentos</strong>
              <span>Confira sua posição, rendimentos e resgates.</span>
            </Link>
          </li>
        </ul>
      </div>
    </>
  );
}
