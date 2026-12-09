import { useState } from 'react';
import { useMutation, useQuery, useSuspenseQuery } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router';
import { Alert, Button, Card, Form, Table } from 'react-bootstrap';
import { useNotificacoes } from '../../d5';
import { mensagemErro } from '../../d5/api';
import { clienteConsultas } from '../../d5/cliente-consultas';
import { PagamentoBoleto } from './PagamentoBoleto';
import {
  chaveBoletos,
  consultaBoletos,
  consultaPorCodigo,
  consultaRecursosPendentes,
  rejeitarBoleto,
  type Boleto,
} from './boleto-api';
import { exibirData, exibirValor } from './formatacao-boleto';

const situacoes: Record<Boleto['situacao'], string> = {
  EM_ABERTO: 'Em aberto',
  REJEITADO: 'Rejeitado',
  REJEITADO_RECORRIDO: 'Rejeitado com recurso',
  LIQUIDADO: 'Liquidado',
};

export function Boletos() {
  const { data } = useSuspenseQuery(consultaBoletos);
  const recursos = useQuery({ ...consultaRecursosPendentes, enabled: !data.indisponivel });
  const [selecionado, selecionar] = useState<{ boleto: Boleto; daLista: boolean } | null>(null);
  const [codigo, definirCodigo] = useState('');
  const { publicar } = useNotificacoes();
  const busca = useForm<{ codigo: string }>();
  const porCodigo = useQuery({ ...consultaPorCodigo(codigo), enabled: codigo !== '' });

  const novaBusca = (entrada: string) => {
    selecionar(null);
    const digitado = entrada.trim();
    if (digitado && digitado === codigo) {
      void porCodigo.refetch();
      return;
    }
    definirCodigo(digitado);
  };

  const boleto = selecionado?.boleto ?? porCodigo.data;
  const daLista = selecionado?.daLista ?? false;

  return (
    <main className="container py-4">
      <h1 className="h3 mb-4">Boletos</h1>
      <p><Link to="/agendamentos/agendamento/pesquisa">Meus agendamentos</Link></p>
      {Boolean(recursos.data?.length) && (
        <section className="mb-4" aria-labelledby="boletos-recursos-pendentes">
          <h2 className="h5" id="boletos-recursos-pendentes">Boletos rejeitados para recurso</h2>
          <ul>
            {recursos.data?.map((item) => (
              <li key={item.identificador}>
                <Link to={`/operacoesbancarias/boleto/${item.identificador}/interposicao`}>
                  Recorrer ao boleto de {exibirValor(item.valorNominal)} com vencimento em {exibirData(item.vencimento)}
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}
      <div className="row g-4">
        <div className="col-lg-6">
          <Card className="mb-4">
            <Card.Body>
              <h2 className="h5">Pagar com código</h2>
              <Form onSubmit={busca.handleSubmit(({ codigo: digitado }) => novaBusca(digitado))}>
                <Form.Group className="mb-3" controlId="boleto-codigo">
                  <Form.Label>Linha digitável ou código de barras</Form.Label>
                  <Form.Control
                    inputMode="numeric"
                    maxLength={80}
                    required
                    {...busca.register('codigo', { required: true, maxLength: 80 })}
                  />
                </Form.Group>
                <Button type="submit" disabled={porCodigo.isFetching}>
                  Consultar boleto
                </Button>
              </Form>
              {porCodigo.isError && (
                <Alert className="mt-3 mb-0" variant="danger">
                  {mensagemErro(porCodigo.error)}
                </Alert>
              )}
            </Card.Body>
          </Card>

          <h2 className="h5">Meus boletos</h2>
          {data.indisponivel ? (
            <Alert variant="warning">{data.indisponivel}</Alert>
          ) : data.boletos.length === 0 ? (
            <p className="text-muted">Nenhum boleto pendente vinculado a você.</p>
          ) : (
            <Table responsive striped>
              <thead>
                <tr>
                  <th scope="col">Beneficiário</th>
                  <th scope="col">Vencimento</th>
                  <th scope="col">Situação</th>
                  <th scope="col">Ação</th>
                </tr>
              </thead>
              <tbody>
                {data.boletos.map((item) => (
                  <tr key={item.identificador}>
                    <td>{item.beneficiario}</td>
                    <td>{exibirData(item.vencimento)}</td>
                    <td>{situacoes[item.situacao]}</td>
                    <td>
                      <Button
                        size="sm"
                        variant="outline-primary"
                        onClick={() => {
                          definirCodigo('');
                          selecionar({ boleto: item, daLista: true });
                        }}
                      >
                        Ver detalhes
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          )}
        </div>
        {boleto && (
          <div className="col-lg-6">
            <Card>
              <Card.Body>
                <h2 className="h5">{boleto.beneficiario}</h2>
                <dl className="row mb-3">
                  <dt className="col-sm-5">Valor nominal</dt>
                  <dd className="col-sm-7">{exibirValor(boleto.valorNominal)}</dd>
                  <dt className="col-sm-5">Vencimento</dt>
                  <dd className="col-sm-7">{exibirData(boleto.vencimento)}</dd>
                  <dt className="col-sm-5">Situação</dt>
                  <dd className="col-sm-7">{situacoes[boleto.situacao]}</dd>
                </dl>
                <PagamentoBoleto
                  key={`${boleto.identificador}-${boleto.situacao}-${daLista}`}
                  boleto={boleto}
                  aoLiquidar={() =>
                    selecionar({ boleto: { ...boleto, situacao: 'LIQUIDADO', rejeicao: null }, daLista })
                  }
                  aoManter={() => {
                    selecionar({
                      boleto: { ...boleto, situacao: 'REJEITADO', rejeicao: null },
                      daLista,
                    });
                    publicar('sucesso', 'Rejeição mantida.');
                  }}
                />
                {daLista && boleto.situacao === 'EM_ABERTO' && (
                  <FormularioRejeicao
                    key={boleto.identificador}
                    boleto={boleto}
                    aoRejeitar={() =>
                      selecionar({ boleto: { ...boleto, situacao: 'REJEITADO' }, daLista })
                    }
                  />
                )}
              </Card.Body>
            </Card>
          </div>
        )}
      </div>
    </main>
  );
}

function FormularioRejeicao({ boleto, aoRejeitar }: { boleto: Boleto; aoRejeitar: () => void }) {
  const { publicar } = useNotificacoes();
  const { register, handleSubmit } = useForm<{ motivo: string }>();
  const rejeicao = useMutation({
    mutationFn: ({ motivo }: { motivo: string }) =>
      rejeitarBoleto(boleto.identificador, motivo.trim()),
    onSuccess: async () => {
      aoRejeitar();
      publicar('sucesso', 'Boleto rejeitado.');
      await clienteConsultas.invalidateQueries({ queryKey: chaveBoletos });
    },
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });

  return (
    <details className="border-top mt-3 pt-3">
      <summary>Rejeitar boleto por suspeita de fraude</summary>
      <Form className="mt-3" onSubmit={handleSubmit((dados) => rejeicao.mutate(dados))}>
        <Form.Group className="mb-3" controlId="boleto-motivo">
          <Form.Label>Motivo da rejeição</Form.Label>
          <Form.Control
            as="textarea"
            rows={3}
            required
            {...register('motivo', { required: true })}
          />
        </Form.Group>
        <Button type="submit" variant="outline-danger" disabled={rejeicao.isPending}>
          Rejeitar boleto
        </Button>
      </Form>
    </details>
  );
}
