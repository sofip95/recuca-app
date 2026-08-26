import subprocess, json

ESQ = "'compartido','seguridad','empleados','documental','contratos','novedades','asistencia'," \
      "'seguridad_social','notificaciones','biblioteca','matrices','firma','capacitaciones','sst','reportes'"
DB = 'recuca_dicc'

def q(sql):
    out = subprocess.run(['psql','-h','/tmp','-p','5433','-U','postgres','-d',DB,'-tAc',sql],
                         capture_output=True, text=True)
    if out.returncode: raise SystemExit(out.stderr)
    return json.loads(out.stdout) if out.stdout.strip() else []

# Solo tablas LOGICAS: se excluyen las particiones (heredan estructura del padre).
FILTRO = f"n.nspname in ({ESQ}) and not exists (select 1 from pg_inherits i where i.inhrelid=c.oid)"

TABLAS = q(f"""
select coalesce(json_agg(t order by esquema, tabla),'[]') from (
 select n.nspname esquema, c.relname tabla, c.relkind='p' as particionada,
        case when c.relkind='p' then pg_get_partkeydef(c.oid) end clave_particion,
        obj_description(c.oid,'pg_class') comentario,
        (select count(*) from pg_inherits i where i.inhparent=c.oid) n_particiones
 from pg_class c join pg_namespace n on n.oid=c.relnamespace
 where c.relkind in ('r','p') and {FILTRO}
) t;""")

COLS = q(f"""
select coalesce(json_agg(t order by esquema, tabla, pos),'[]') from (
 select n.nspname esquema, c.relname tabla, a.attnum pos, a.attname columna,
        format_type(a.atttypid,a.atttypmod) tipo,
        a.attnotnull as es_obligatoria,
        pg_get_expr(d.adbin,d.adrelid) defecto,
        a.attidentity <> '' as identidad,
        a.attgenerated <> '' as generado,
        col_description(c.oid,a.attnum) comentario
 from pg_attribute a
 join pg_class c on c.oid=a.attrelid
 join pg_namespace n on n.oid=c.relnamespace
 left join pg_attrdef d on d.adrelid=c.oid and d.adnum=a.attnum
 where c.relkind in ('r','p') and a.attnum>0 and not a.attisdropped and {FILTRO}
) t;""")

CONS = q(f"""
select coalesce(json_agg(t order by esquema, tabla, tipo, nombre),'[]') from (
 select n.nspname esquema, c.relname tabla, con.conname nombre, con.contype tipo,
        pg_get_constraintdef(con.oid) definicion
 from pg_constraint con join pg_class c on c.oid=con.conrelid
 join pg_namespace n on n.oid=c.relnamespace
 where c.relkind in ('r','p') and {FILTRO}
) t;""")

IDX = q(f"""
select coalesce(json_agg(t order by esquema, tabla, indice),'[]') from (
 select n.nspname esquema, c.relname tabla, i.relname indice,
        pg_get_indexdef(x.indexrelid) definicion,
        x.indisunique unico, x.indisprimary primaria
 from pg_index x join pg_class c on c.oid=x.indrelid
 join pg_class i on i.oid=x.indexrelid
 join pg_namespace n on n.oid=c.relnamespace
 where c.relkind in ('r','p') and {FILTRO}
) t;""")

REFS = q(f"""
select coalesce(json_agg(t order by esquema, tabla, origen),'[]') from (
 select tn.nspname esquema, tc.relname tabla,
        sn.nspname||'.'||sc.relname origen, con.conname
 from pg_constraint con
 join pg_class sc on sc.oid=con.conrelid join pg_namespace sn on sn.oid=sc.relnamespace
 join pg_class tc on tc.oid=con.confrelid join pg_namespace tn on tn.oid=tc.relnamespace
 where con.contype='f' and tn.nspname in ({ESQ})
) t;""")

VISTAS = q(f"""
select coalesce(json_agg(t order by esquema, vista),'[]') from (
 select n.nspname esquema, c.relname vista, obj_description(c.oid,'pg_class') comentario,
        pg_get_viewdef(c.oid, true) definicion,
        (select json_agg(json_build_object('columna',a.attname,'tipo',format_type(a.atttypid,a.atttypmod),
                                           'comentario',col_description(c.oid,a.attnum)) order by a.attnum)
           from pg_attribute a where a.attrelid=c.oid and a.attnum>0 and not a.attisdropped) columnas
 from pg_class c join pg_namespace n on n.oid=c.relnamespace
 where c.relkind='v' and n.nspname in ({ESQ})
) t;""")

FUNCS = q(f"""
select coalesce(json_agg(t order by esquema, firma),'[]') from (
 select n.nspname esquema, p.oid::regprocedure::text firma,
        obj_description(p.oid,'pg_proc') comentario
 from pg_proc p join pg_namespace n on n.oid=p.pronamespace
 where n.nspname in ({ESQ})
) t;""")

PART = q("""
select coalesce(json_agg(t order by particion),'[]') from (
 select np.nspname||'.'||cp.relname padre, c.relname particion,
        pg_get_expr(c.relpartbound,c.oid) rango
 from pg_inherits i
 join pg_class c on c.oid=i.inhrelid
 join pg_class cp on cp.oid=i.inhparent
 join pg_namespace np on np.oid=cp.relnamespace
 where c.relkind in ('r','p')
) t;""")

EXT = q("select coalesce(json_agg(t order by extname),'[]') from (select extname, extversion from pg_extension where extname<>'plpgsql') t;")

PRIV = q(f"""
select coalesce(json_agg(t order by esquema, tabla),'[]') from (
 select n.nspname esquema, c.relname tabla,
        array_to_string(array(select privilege_type from information_schema.table_privileges
          where table_schema=n.nspname and table_name=c.relname and grantee='recuca_app' order by 1),', ') app
 from pg_class c join pg_namespace n on n.oid=c.relnamespace
 where c.relkind in ('r','p') and {FILTRO}
) t;""")

json.dump({'tablas':TABLAS,'cols':COLS,'cons':CONS,'idx':IDX,'refs':REFS,'vistas':VISTAS,
           'funcs':FUNCS,'part':PART,'ext':EXT,'priv':PRIV},
          open('catalogo_v2.json','w'), ensure_ascii=False)
print('tablas',len(TABLAS),'| columnas',len(COLS),'| restricciones',len(CONS),'| indices',len(IDX),
      '| refs',len(REFS),'| vistas',len(VISTAS),'| funciones',len(FUNCS),'| particiones',len(PART),
      '| extensiones',len(EXT))
