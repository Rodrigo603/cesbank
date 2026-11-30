import { useState } from 'react';
import { useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { consultaContratos, reais, situacaoLegivel } from './emprestimo.api';
import estilos from './emprestimo.module.css';
export { loaderContratos as loader } from './emprestimo.api';
export function ContratosEmprestimo() {
  const [pagina, setPagina] = useState(0);
  const { data } = useSuspenseQuery(consultaContratos(pagina));
  return (
    <main className={estilos['tela']}>
      <h1>Meus contratos</h1>
      <nav className={estilos['navegacao']}>
        <Link to="/credito/proposta-credito/inclusao">Simular empréstimo</Link>
        <Link to="/inicio">Início</Link>
      </nav>
      <section className={estilos['cartao']}>
        {data.contratos.length === 0 ? (
          <p>Nenhum contrato encontrado.</p>
        ) : (
          <div className={estilos['rolagem']}>
            <table>
              <thead>
                <tr>
                  <th>Contrato</th>
                  <th>Valor contratado</th>
                  <th>Principal restante</th>
                  <th>Situação</th>
                  <th>Ação</th>
                </tr>
              </thead>
              <tbody>
                {data.contratos.map((c) => (
                  <tr key={c.identificador}>
                    <td>{c.identificador}</td>
                    <td>{reais(c.valor)}</td>
                    <td>{reais(c.saldoPrincipal)}</td>
                    <td>
                      <span className={estilos['estado']}>{situacaoLegivel(c.situacao)}</span>
                    </td>
                    <td>
                      <Link to={`/credito/contrato-emprestimo/${c.identificador}/visualizacao`}>
                        Ver contrato
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <div className={estilos['acoes']}>
          <button
            className={estilos['secundario']}
            type="button"
            disabled={pagina === 0}
            onClick={() => setPagina((p) => p - 1)}
          >
            Anterior
          </button>
          <span>
            Página {pagina + 1} · {data.total} contratos
          </span>
          <button
            className={estilos['secundario']}
            type="button"
            disabled={(pagina + 1) * 20 >= data.total}
            onClick={() => setPagina((p) => p + 1)}
          >
            Próxima
          </button>
        </div>
      </section>
    </main>
  );
}
