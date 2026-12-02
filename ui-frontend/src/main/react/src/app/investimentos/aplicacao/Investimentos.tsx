import { useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { formatarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import { nomesTipoAtivo } from '../produtoinvestimento/produto.api';
import { baseAplicacao, consultaInvestimentos, nomesSituacao } from './aplicacao.api';
import { PainelMercado } from './PainelMercado';

export const loader = () => clienteConsultas.ensureQueryData(consultaInvestimentos);

export function Resultado({ valor }: { valor: string }) {
  const negativo = valor.startsWith('-');
  return (
    <span className={estilos[negativo ? 'negativo' : 'positivo']}>
      {(negativo ? '− ' : '+ ') + formatarValor(valor.replace('-', ''))}
    </span>
  );
}

export function Investimentos() {
  const { data } = useSuspenseQuery(consultaInvestimentos);
  const { posicao, aplicacoes } = data;
  return (
    <main className={estilos['tela']}>
      <h1>Meus investimentos</h1>
      <div className={estilos['acoes']}>
        <Link to={baseAplicacao + '/inclusao'}>Nova aplicação</Link>
        <Link to="/investimentos/produto-investimento/pesquisa">Produtos</Link>
      </div>
      <PainelMercado />
      <section className={estilos['cartao']} aria-labelledby="titulo-posicao">
        <h2 id="titulo-posicao">Posição consolidada</h2>
        {posicao.itens.length === 0 ? (
          <p>Nenhuma aplicação ativa.</p>
        ) : (
          <table className={estilos['tabela']}>
            <thead>
              <tr>
                <th>Produto</th>
                <th>Tipo</th>
                <th className={estilos['valor']}>Aplicado</th>
                <th className={estilos['valor']}>Rendimento ou resultado</th>
                <th className={estilos['valor']}>Valor atual</th>
              </tr>
            </thead>
            <tbody>
              {posicao.itens.map((i) => (
                <tr key={i.produto}>
                  <td>{i.nome}</td>
                  <td>{nomesTipoAtivo[i.tipoAtivo]}</td>
                  <td className={estilos['valor']}>{formatarValor(i.valorAplicado)}</td>
                  <td className={estilos['valor']}>
                    <Resultado valor={i.resultado} />
                  </td>
                  <td className={estilos['valor']}>{formatarValor(i.valorAtual)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td colSpan={2}>Total</td>
                <td className={estilos['valor']}>{formatarValor(posicao.totalAplicado)}</td>
                <td />
                <td className={estilos['valor']}>{formatarValor(posicao.totalAtual)}</td>
              </tr>
            </tfoot>
          </table>
        )}
      </section>
      <section className={estilos['cartao']} aria-labelledby="titulo-aplicacoes">
        <h2 id="titulo-aplicacoes">Aplicações</h2>
        <table className={estilos['tabela']}>
          <thead>
            <tr>
              <th>Data</th>
              <th>Produto</th>
              <th className={estilos['valor']}>Aplicado</th>
              <th className={estilos['valor']}>Saldo</th>
              <th>Situação</th>
              <th>
                <span className="visually-hidden">Ações</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {aplicacoes.map((a) => (
              <tr key={a.identificador}>
                <td>{a.dataAplicacao.split('-').reverse().join('/')}</td>
                <td>
                  {a.nomeProduto}
                  {a.codigoNegociacao && ` · ${a.quantidade} ações`}
                </td>
                <td className={estilos['valor']}>{formatarValor(a.valorAplicado)}</td>
                <td className={estilos['valor']}>{formatarValor(a.saldo)}</td>
                <td>{nomesSituacao[a.situacao]}</td>
                <td>
                  <Link
                    to={baseAplicacao + '/' + encodeURIComponent(a.identificador) + '/visualizacao'}
                  >
                    Detalhes
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </main>
  );
}
