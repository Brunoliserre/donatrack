package ar.edu.utn.frba.dds.logistica.repositories;

import org.bson.Document;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Ids numéricos para los choferes: un contador en Mongo que se incrementa de forma atómica. */
@Component
public class SecuenciaChoferes {
    private final MongoTemplate mongo;

    public SecuenciaChoferes(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public long proximoId() {
        Document contador = mongo.findAndModify(Query.query(Criteria.where("_id").is("choferes")),
                new Update().inc("valor", 1L), FindAndModifyOptions.options().returnNew(true).upsert(true),
                Document.class, "contadores");
        return ((Number) contador.get("valor")).longValue();
    }
}
