import { useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Alert, Button, Card, Form } from 'react-bootstrap';
import { useParams } from 'react-router';
import { useNotificacoes } from '../../d5';
import { mensagemErro } from '../../d5/api';
import { clienteConsultas } from '../../d5/cliente-consultas';
import { chaveBoletos, recorrerBoleto } from './boleto-api';

interface FormularioRecurso {
  justificativa: string;
  anexos: string;
}

function referencias(texto: string) {
  return texto
    .split(/\r?\n/)
    .map((linha) => linha.trim())
    .filter(Boolean);
}

export function InterposicaoRecurso() {
  const { identificador = '' } = useParams();
  const { publicar } = useNotificacoes();
  const { register, handleSubmit, formState } = useForm<FormularioRecurso>();
  const recurso = useMutation({
    mutationFn: ({ justificativa, anexos }: FormularioRecurso) =>
      recorrerBoleto(identificador, justificativa.trim(), referencias(anexos)),
    onSuccess: () => clienteConsultas.invalidateQueries({ queryKey: chaveBoletos }),
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });

  return (
    <main className="container py-4">
      <div className="row">
        <div className="col-lg-7">
          <h1 className="h3 mb-4">Recurso do beneficiário</h1>
          {recurso.isSuccess ? (
            <Alert variant="success">Recurso enviado para análise do cliente.</Alert>
          ) : (
            <Card>
              <Card.Body>
                <Form onSubmit={handleSubmit((dados) => recurso.mutate(dados))}>
                  <Form.Group className="mb-3" controlId="recurso-justificativa">
                    <Form.Label>Justificativa</Form.Label>
                    <Form.Control
                      as="textarea"
                      rows={4}
                      required
                      {...register('justificativa', {
                        validate: (texto) => texto.trim().length > 0,
                      })}
                    />
                  </Form.Group>
                  <Form.Group className="mb-3" controlId="recurso-anexos">
                    <Form.Label>Referências dos anexos</Form.Label>
                    <Form.Control
                      as="textarea"
                      rows={3}
                      required
                      isInvalid={Boolean(formState.errors.anexos)}
                      {...register('anexos', {
                        validate: (texto) =>
                          referencias(texto).length > 0 || 'Informe pelo menos uma referência.',
                      })}
                    />
                    <Form.Text>Informe uma referência por linha.</Form.Text>
                    <Form.Control.Feedback type="invalid">
                      {formState.errors.anexos?.message}
                    </Form.Control.Feedback>
                  </Form.Group>
                  <Button type="submit" disabled={recurso.isPending}>
                    Enviar recurso
                  </Button>
                </Form>
              </Card.Body>
            </Card>
          )}
        </div>
      </div>
    </main>
  );
}
