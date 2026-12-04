import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, useNavigate } from 'react-router';
import { Alert, Button, Card, Form } from 'react-bootstrap';
import { useNotificacoes } from '../../../d5';
import { mensagemErro } from '../../../d5/api';
import { clienteConsultas } from '../../../d5/cliente-consultas';
import { analisarCartao, consultaCartoes, emitirCartao, reais, ROTA_CARTAO, situacoes } from './cartao-api';
import { atualizarConsultasCartao, publicarEventoCartao } from './eventos-cartao';

export const loader = () => clienteConsultas.ensureQueryData(consultaCartoes);

export function Cartoes() {
  const { data } = useSuspenseQuery(consultaCartoes);
  const navegar = useNavigate();
  const { publicar } = useNotificacoes();
  const form = useForm<{ conta: string }>({ defaultValues: { conta: '' } });
  const analise = useMutation({
    mutationFn: analisarCartao,
    onError: (erro: unknown) => publicar('erro', mensagemErro(erro)),
  });
  const emissao = useMutation({
    mutationFn: emitirCartao,
    onSuccess: (cartao) => publicarEventoCartao(
      { tipo: 'emitido', cartao },
      atualizarConsultasCartao,
      ({ cartao: emitido }) => navegar(ROTA_CARTAO + '/' + emitido.identificador + '/visualizacao'),
    ),
    onError: (erro: unknown) => publicar('erro', mensagemErro(erro)),
  });

  return (
    <main className="container py-4">
      <h1 className="h3 mb-4">Cartões de crédito</h1>
      <div className="row g-4">
        <div className="col-lg-7">
          <h2 className="h5">Meus cartões</h2>
          {data.cartoes.length === 0 && <p className="text-body-secondary">Você ainda não tem cartões emitidos.</p>}
          <div className="vstack gap-3">
            {data.cartoes.map((cartao) => (
              <Card key={cartao.identificador}>
                <Card.Body className="d-flex justify-content-between align-items-center gap-3 flex-wrap">
                  <div>
                    <h3 className="h6 mb-1">Conta {data.contas.find(c => c.identificador === cartao.conta)?.numero ?? cartao.conta}</h3>
                    <p className="mb-0">{situacoes[cartao.situacao]} · {reais(cartao.limiteDisponivel)} disponíveis</p>
                  </div>
                  <Link className="btn btn-outline-primary" to={ROTA_CARTAO + '/' + cartao.identificador + '/visualizacao'}>
                    Gerenciar cartão
                  </Link>
                </Card.Body>
              </Card>
            ))}
          </div>
        </div>
        <div className="col-lg-5">
          <Card>
            <Card.Body>
              <h2 className="h5">Solicitar cartão</h2>
              {data.contas.length === 0 ? (
                <p className="text-body-secondary mb-0">Você precisa de uma conta bancária ativa em reais.</p>
              ) : (
                <Form onSubmit={form.handleSubmit(({ conta }) => analise.mutate(conta))}>
                  <Form.Group controlId="cartao-conta" className="mb-3">
                    <Form.Label>Conta bancária</Form.Label>
                    <Form.Select required {...form.register('conta', { required: true, onChange: () => analise.reset() })}
                      disabled={analise.isPending || emissao.isPending}>
                      <option value="">Selecione a conta</option>
                      {data.contas.map(conta => <option key={conta.identificador} value={conta.identificador}>{conta.numero}</option>)}
                    </Form.Select>
                  </Form.Group>
                  <Button type="submit" disabled={analise.isPending || emissao.isPending}>Analisar elegibilidade</Button>
                </Form>
              )}
              {analise.data && (
                <Alert className="mt-3 mb-0" variant={analise.data.aprovada ? 'success' : 'warning'}>
                  <p>{analise.data.criterio}</p>
                  {analise.data.aprovada && (
                    <>
                      <p>Limite aprovado: <strong>{reais(analise.data.limite)}</strong></p>
                      <Button disabled={emissao.isPending || analise.isPending}
                        onClick={() => analise.variables && emissao.mutate(analise.variables)}>
                        Emitir cartão
                      </Button>
                    </>
                  )}
                </Alert>
              )}
            </Card.Body>
          </Card>
        </div>
      </div>
    </main>
  );
}
