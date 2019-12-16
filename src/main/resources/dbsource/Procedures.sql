CREATE OR REPLACE FUNCTION future
    RETURN timestamp DETERMINISTIC
AS
BEGIN
    RETURN timestamp '9999-12-31 23:59:59';
END future;
--%%

CREATE OR REPLACE FUNCTION now
    RETURN timestamp
AS
BEGIN
    RETURN CURRENT_TIMESTAMP;
END now;
--%%

CREATE OR REPLACE FUNCTION validtime(vfrom in timestamp, vto in timestamp, tm in TIMESTAMP)
    RETURN number
AS
BEGIN
    if ((tm >= vfrom) and (tm < vto)) then
        return 1;
    else
        return 0;
    end if;
END validtime;
--%%

CREATE OR REPLACE FUNCTION validinterval(s in timestamp, e in timestamp, s2 in TIMESTAMP, e2 in TIMESTAMP)
    RETURN number
AS
BEGIN --should be comutative hence conditions are doubled
if     ((e <= s2) or (e2 <= s)) then --intervals touch but does not overlap
    return 0;
elsif (((e > s2) and (s <= e2)) or
       ((e2 > s) and (s2 <= e))) then
    return 1;
elsif ((s>s2) or
       (s2>s)) then
    return 1;
end if;
return 0;
END validinterval;
--%%

CREATE OR REPLACE FUNCTION validinterval_type(A_VTS in timestamp, A_VTE in timestamp, D_VTS in TIMESTAMP, D_VTE in TIMESTAMP)
    RETURN number
AS
BEGIN
    if (( A_VTS > A_VTE ) or ( D_VTS > D_VTE )) then
        dbms_output.put_line(a_vts || a_vte || d_vts || d_vte);
        RAISE_APPLICATION_ERROR(-20002,'Start of interval has to be earlier than end of the interval');
    elsif ((A_VTE <= D_VTS) or (A_VTS >= D_VTE)) then
        return 1;
    elsif ((D_VTS between A_VTS AND A_VTE) AND A_VTE <= D_VTE) then
        return 2;
    elsif ((D_VTS between A_VTS AND A_VTE) AND (D_VTE between A_VTS AND A_VTE)) then
        return 3;
    elsif ((A_VTS between D_VTS AND D_VTE) AND (A_VTE between D_VTS AND D_VTE)) then
        return 4;
    elsif ((A_VTS between D_VTS AND D_VTE) AND A_VTE > D_VTE) then
        return 5;
    end if;
    return 0;
END validinterval_type;
--%%

-- Creating TRIGGER
CREATE OR REPLACE TRIGGER check_interval_overlap_objects
    BEFORE INSERT
    on objects
    FOR EACH ROW

DECLARE
    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    is_overlap NUMBER;
    c_id_val NUMBER;
    CURSOR c_ids is SELECT object_id FROM objects WHERE oid = :new.oid;

BEGIN
    OPEN c_ids;
    LOOP --loop over all records with same oid = oid_val but different id
    FETCH c_ids into c_id_val;
    EXIT WHEN c_ids%notfound;
    SELECT vfrom, vto INTO a_vts, a_vte FROM objects WHERE object_id = c_id_val;
    is_overlap := validinterval(:new.vfrom, :new.vto, a_vts, a_vte);
    if( is_overlap = 1) then
        RAISE_APPLICATION_ERROR(-20000,'Cannot insert record. Object intervals overlap.');
    end if;
    END LOOP;
    CLOSE c_ids;
END;
--%%


CREATE OR REPLACE TRIGGER check_interval_overlap_ownership
    BEFORE INSERT
    on ownership
    FOR EACH ROW
DECLARE

    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    is_overlap NUMBER;
    c_id_val NUMBER;
    CURSOR c_ids IS SELECT ow.ownership_id
                    FROM ownership ow JOIN objects ob ON ow.oid_fk = ob.object_id
                    WHERE ob.oid
                              IN (    SELECT oid
                                      FROM objects
                                      WHERE object_id = :new.oid_fk);

BEGIN
    OPEN c_ids;
    dbms_output.put_line(' trigger check ownership newOidfk '|| :new.oid_fk);
    LOOP --loop over all records with same oid = oid_val but different id
    FETCH c_ids into c_id_val;
    EXIT WHEN c_ids%notfound;
    SELECT vfrom, vto INTO a_vts, a_vte FROM ownership WHERE ownership_id = c_id_val;

    is_overlap := validinterval(:new.vfrom, :new.vto, a_vts, a_vte);
    dbms_output.put_line('s1: ' || :new.vfrom || ' e1: ' || :new.vto || ' s2: ' || a_vts || ' e2: ' || a_vte || ' over: ' || is_overlap);
    if( is_overlap = 1) then
        RAISE_APPLICATION_ERROR(-20000,'Cannot insert record. Ownership intervals overlap.');
    end if;
    END LOOP;
    CLOSE c_ids;
END;
--%%

CREATE OR REPLACE PROCEDURE update_vto(tbl_name VARCHAR2, id_name VARCHAR2, id_val VARCHAR2, end_time TIMESTAMP)
    IS
BEGIN
    declare
        sql_u VARCHAR(255);
        sql_where VARCHAR(255);
    begin
        sql_where := ' WHERE @ID_NAME = @ID_VAL';
        sql_where := REPLACE(sql_where, '@ID_NAME', id_name);
        sql_where := REPLACE(sql_where, '@ID_VAL', id_val);

        sql_u := 'UPDATE @TBL_NAME SET vto =  TO_TIMESTAMP(''@END_TIME'')' || sql_where;
        sql_u := REPLACE(sql_u, '@TBL_NAME', tbl_name);
        sql_u := REPLACE(sql_u, '@END_TIME', end_time);
        EXECUTE IMMEDIATE sql_u;
        dbms_output.put_line('update_vto: '|| sql_u);
    end;
END update_vto;
--%%

CREATE OR REPLACE PROCEDURE update_vfrom(tbl_name VARCHAR2, id_name VARCHAR2, id_val VARCHAR2, start_time TIMESTAMP)
    IS
BEGIN
    declare
        sql_u VARCHAR(255);
        sql_where VARCHAR(255);
    begin
        sql_where := ' WHERE @ID_NAME = @ID_VAL';
        sql_where := REPLACE(sql_where, '@ID_NAME', id_name);
        sql_where := REPLACE(sql_where, '@ID_VAL', id_val);

        sql_u := 'UPDATE @TBL_NAME SET vfrom = TO_TIMESTAMP(''@START_TIME'')' || sql_where;
        sql_u := REPLACE(sql_u, '@TBL_NAME', tbl_name);
        sql_u := REPLACE(sql_u, '@START_TIME', start_time);
        EXECUTE IMMEDIATE sql_u;
        dbms_output.put_line('update_vfrom: '|| sql_u);
    end;
END update_vfrom;
--%%

CREATE OR REPLACE PROCEDURE delete_all(tbl_name VARCHAR2, id_name VARCHAR2, id_val VARCHAR2)
    IS
BEGIN
    declare
        sql_d VARCHAR(255);
        sql_where VARCHAR(255);
        c_id_val NUMBER;
        CURSOR c_ownership_ids IS SELECT ownership_id FROM ownership WHERE oid_fk = id_val;
    begin
        IF tbl_name = 'objects' THEN
            OPEN c_ownership_ids;
            LOOP
                FETCH c_ownership_ids INTO c_id_val; --Iterujem cez objekty s danym idckom
                EXIT WHEN c_ownership_ids%notfound;
                DELETE FROM ownership WHERE ownership_id = c_id_val;
            END LOOP;
            CLOSE c_ownership_ids;
        END IF;
        sql_where := ' WHERE @ID_NAME = @ID_VAL';
        sql_where := REPLACE(sql_where, '@ID_NAME', id_name);
        sql_where := REPLACE(sql_where, '@ID_VAL', id_val);

        sql_d := 'DELETE FROM @TBL_NAME ' || sql_where;
        sql_d := REPLACE(sql_d, '@TBL_NAME', tbl_name);
        EXECUTE IMMEDIATE sql_d;
        dbms_output.put_line('delete_all: '|| sql_d);
    end;
END delete_all;
--%%

CREATE OR REPLACE FUNCTION insert_ownership_cmd (
    owner_fk_v NUMBER,
    oid_fk_v NUMBER,
    i_vts_v TIMESTAMP,
    i_vte_v TIMESTAMP )
    RETURN NUMBER AS
    new_id NUMBER;
BEGIN
    INSERT INTO ownership (owner_fk, oid_fk, vfrom, vto)
    VALUES ( owner_fk_v, oid_fk_v, i_vts_v, i_vte_v)
    RETURNING ownership_id INTO new_id;
    RETURN new_id;
END;
--%%

CREATE OR REPLACE PROCEDURE insert_ownership (
    owner_fk_v NUMBER,
    oid_fk_v NUMBER, --this is object_id of some object NOT his OID
    vfrom_v TIMESTAMP,
    vto_v TIMESTAMP ) AS
--DECLARE
    op_type NUMBER;
    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    oid_val NUMBER;
    new_id NUMBER;
    c_id_val NUMBER;
    i_vts TIMESTAMP;
    i_vte TIMESTAMP;
    inserted_whole BOOLEAN;
    min_vts TIMESTAMP;
    max_vte TIMESTAMP;
    CURSOR c_ids_objects IS SELECT object_id
                            FROM objects
                            WHERE oid IN (  SELECT oid
                                            FROM objects
                                            WHERE object_id = oid_fk_v);

BEGIN
    i_vts := vfrom_v;
    i_vte := vto_v;
    inserted_whole := false;
    SAVEPOINT before_insert_ownership;
    OPEN c_ids_objects;
    LOOP
        FETCH c_ids_objects INTO c_id_val; --Iterujem cez objekty s danym idckom
        EXIT WHEN c_ids_objects%notfound;

        SELECT object_id, vfrom, vto INTO oid_val, a_vts, a_vte FROM objects WHERE object_id = c_id_val;
        op_type := validinterval_type(a_vts, a_vte, i_vts, i_vte);
        dbms_output.put_line('operation type: ' || op_type || ' object id: ' || c_id_val || ' oid_fk: ' || oid_fk_v);

        IF op_type = 1 then
            dbms_output.put_line('Insert nothing, interval out of range');
        ELSIF op_type = 2 THEN --insert start of interval -----XXX + update I_VTS
            new_id := insert_ownership_cmd(owner_fk_v, oid_val, i_vts, a_vte);
            min_vts := get_min_timestamp(min_vts, i_vts);
            max_vte := get_max_timestamp(max_vte, a_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        ELSIF op_type = 3 THEN --insert whole
            new_id := insert_ownership_cmd(owner_fk_v, oid_val, i_vts, i_vte);
            inserted_whole := true;
            EXIT;
        ELSIF op_type = 4 THEN
            new_id := insert_ownership_cmd(owner_fk_v, oid_val, a_vts, a_vte);
            min_vts := get_min_timestamp(min_vts, a_vts);
            max_vte := get_max_timestamp(max_vte, a_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        ELSIF op_type = 5 THEN -- insert end of interval xxx---- + update I_VTE
            new_id := insert_ownership_cmd(owner_fk_v, oid_val, a_vts, i_vte);
            min_vts := get_min_timestamp(min_vts, a_vts);
            max_vte := get_max_timestamp(max_vte, i_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        END IF;
    END LOOP; --CURSOR END
    CLOSE c_ids_objects;

    IF min_vts = NULL OR max_vte = NULL THEN
        inserted_whole := false;
    ELSIF min_vts = i_vts AND max_vte = i_vte  THEN
        inserted_whole := true;
    END IF;
    IF inserted_whole = false THEN
        ROLLBACK TO before_insert_ownership;
        RAISE_APPLICATION_ERROR(-20002,'Cannot insert owership, check object intervals');
    ELSE
        dbms_output.put_line('Ownership sucessfully inserted.');
        COMMIT;
    END IF;

END insert_ownership;
--%%

CREATE OR REPLACE FUNCTION get_min_timestamp( act_min TIMESTAMP, compare TIMESTAMP)
    RETURN TIMESTAMP AS
BEGIN
    if act_min is NULL THEN
        return compare;
    elsif (compare < act_min) THEN
        return compare;
    else return act_min;
    end if;
END;
--%%

CREATE OR REPLACE FUNCTION get_max_timestamp( act_max TIMESTAMP, compare TIMESTAMP)
    RETURN TIMESTAMP AS
BEGIN
    if act_max is NULL THEN
        return compare;
    elsif (compare > act_max) THEN
        return compare;
    else return act_max;
    end if;
END;
--%%

CREATE OR REPLACE PROCEDURE t_delete ( tbl_name VARCHAR2, id_name VARCHAR2, oid_val number, d_vts TIMESTAMP, d_vte TIMESTAMP) AS
    --variables
    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    op_type NUMBER;
    sql_v VARCHAR2(255);
    sql_where VARCHAR2(255);
    new_id NUMBER;
    c_id_val NUMBER;
    id_val VARCHAR2(30);
    --cursor
    c_get_ids SYS_REFCURSOR;
    --exceptions
    INCORRECT_INTERVAL EXCEPTION;
BEGIN
    IF (tbl_name = 'objects') THEN
        OPEN c_get_ids FOR
            SELECT object_id FROM objects WHERE oid = oid_val;
    ELSIF (tbl_name = 'ownership') THEN
        OPEN c_get_ids FOR
            SELECT ow.ownership_id
            FROM ownership ow JOIN objects ob ON ow.oid_fk = ob.object_id
            WHERE ob.oid = ( SELECT oid
                             FROM objects
                             WHERE object_id = oid_val); --oid_val is id of some object
    ELSE RAISE_APPLICATION_ERROR(-20001,tbl_name || ' is not known temporal table.');
    END IF;

    LOOP --loop over all records with same oid = oid_val but different id
    FETCH c_get_ids into c_id_val;
    EXIT WHEN c_get_ids%notfound;
    dbms_output.put_line('Delete interval on record with id = '||c_id_val);
    id_val := to_char(c_id_val);
    sql_v := 'SELECT vfrom, vto FROM @TBL_NAME ';
    sql_v := REPLACE(sql_v, '@TBL_NAME', tbl_name);
    ----
    sql_where := ' WHERE @ID_NAME = @ID_VAL';
    sql_where := REPLACE(sql_where, '@ID_NAME', id_name);
    sql_where := REPLACE(sql_where, '@ID_VAL', id_val);
    ----
    sql_v := sql_v || sql_where;

    EXECUTE IMMEDIATE  sql_v  INTO a_vts, a_vte; --find out interval range and save to variables
    dbms_output.put_line(a_vts || a_vte);

    op_type := validinterval_type(a_vts, a_vte, d_vts, d_vte);
    dbms_output.put_line(op_type);

    IF op_type = 1 then
        dbms_output.put_line('Delete nothing, interval out of range');
    ELSIF op_type = 2 THEN --delete end of interval -----XXX
        update_vto(tbl_name, id_name, id_val, d_vts);
    ELSIF op_type = 3 THEN --delete inside -----XXXXX-----
        declare
            r_objects objects%ROWTYPE;
            r_ownership ownership%ROWTYPE;
        begin
            update_vto(tbl_name, id_name, id_val, d_vts);
            IF tbl_name = 'objects' THEN
                --------- OBJECTS ----------
                SELECT * INTO r_objects FROM objects WHERE object_id = id_val;
                new_id := insert_object ( r_objects.shape, r_objects.title, r_objects.object_type, r_objects.oid, d_vte, a_vte); --end of interval with old data
            ELSIF tbl_name = 'ownership' THEN
                --------- OWNERSHIP --------
                SELECT * INTO r_ownership FROM ownership WHERE ownership_id = id_val;
                insert_ownership (r_ownership.owner_fk, r_ownership.oid_fk, d_vte, a_vte);
            ELSE RAISE_APPLICATION_ERROR(-20001,tbl_name || ' is not known temporal table.');
            END IF;
            dbms_output.put_line('new data inserted with id='|| new_id);
        end;
    ELSIF op_type = 4 THEN -- delete all XXXXX
        dbms_output.put_line('Delete all from ' || tbl_name || ' with id ' || id_val);
        delete_all(tbl_name, id_name, id_val);
    ELSIF op_type = 5 THEN -- delete start of interval XXXX-----
        update_vfrom(tbl_name, id_name, id_val, d_vte);
    END IF;
    END LOOP;
    CLOSE c_get_ids;
    declare
        object_id_v NUMBER;
    begin
        IF (tbl_name = 'objects') THEN --Check referential integrity between temporal data: DELETE SAME INTERVAL FOR OWNERSHIP
            SELECT object_id  INTO object_id_v FROM objects WHERE oid = oid_val AND rownum = 1;
            t_delete( 'ownership' , 'ownership_id' , object_id_v , d_vts , d_vte);
        END IF;
    end;
    commit;
END t_delete;
--%%

CREATE OR REPLACE FUNCTION insert_object (
    shape SDO_GEOMETRY,
    title VARCHAR2,
    object_type VARCHAR2,
    oid_val NUMBER,
    vfrom TIMESTAMP,
    vto TIMESTAMP )
    RETURN NUMBER AS
    new_id number;

BEGIN
    INSERT INTO objects (shape, title, object_type, oid, vfrom, vto)
    VALUES(shape, title, object_type, oid_val, vfrom, vto)
    RETURNING object_id INTO new_id;
    return new_id;
END insert_object;
--%%


CREATE OR REPLACE PROCEDURE t_update_object(
    shape_v SDO_GEOMETRY,
    title_v VARCHAR2,
    object_type_v VARCHAR2,
    oid_val NUMBER,
    u_vts TIMESTAMP,
    u_vte TIMESTAMP) AS
    --variables
    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    op_type NUMBER;
    new_id NUMBER;
    id_val NUMBER;
    tbl_name VARCHAR(20);
    id_name VARCHAR(20);
--cursor
    CURSOR c_ids is SELECT object_id FROM objects WHERE oid = oid_val;
--exceptions
    INCORRECT_INTERVAL EXCEPTION;
BEGIN
    tbl_name := 'objects';
    id_name := 'object_id';

    OPEN c_ids;
    LOOP --loop over all records with same oid = oid_val but different id
    FETCH c_ids into id_val;
    EXIT WHEN c_ids%notfound;
    dbms_output.put_line('Updating interval on record with id = '|| id_val);
    SELECT vfrom, vto INTO a_vts, a_vte FROM objects WHERE object_id = id_val;
    dbms_output.put_line(a_vts || a_vte);

    op_type := validinterval_type(a_vts, a_vte, u_vts, u_vte);
    dbms_output.put_line('operation type: ' || op_type);

    IF op_type = 1 then
        dbms_output.put_line('Update nothing, interval out of range');
    ELSIF op_type = 2 THEN --delete end of interval -----XXX + insert deleted interval as new with updated data
        update_vto(tbl_name, id_name, to_char(id_val), u_vts);
        new_id := insert_object ( shape_v, title_v, object_type_v, oid_val, u_vts, a_vte);
        t_update_ownership( null, new_id, u_vts, a_vte);
        dbms_output.put_line('new data inserted with id='|| new_id);
    ELSIF op_type = 3 THEN --delete inside -----XXXXX----- + insert deleted interval as new with updated data
        declare
            r_objects objects%ROWTYPE;
        begin
            update_vto(tbl_name, id_name, to_char(id_val), u_vts);
            --------- OBJECTS ----------
            SELECT * INTO r_objects FROM objects WHERE object_id = id_val;
            new_id := insert_object ( r_objects.shape, r_objects.title, r_objects.object_type, r_objects.oid, u_vte, a_vte); --end of interval with old data
            t_update_ownership( null, new_id, u_vte, a_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
            new_id := insert_object(shape_v, title_v, object_type_v, oid_val, u_vts, u_vte); --inside interval with updated data
            t_update_ownership( null, new_id, u_vts, u_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        end;
    ELSIF op_type = 4 THEN -- update all XXXXX
        UPDATE objects SET shape = shape_v, title = title_v, object_type = object_type_v, oid = oid_val WHERE object_id = id_val;
        dbms_output.put_line('updating whole data for object with id= '|| id_val);
    ELSIF op_type = 5 THEN -- update start of interval XXXX-----
        update_vfrom(tbl_name, id_name, to_char(id_val), u_vte);
        new_id := insert_object(shape_v, title_v, object_type_v, oid_val, a_vts, u_vte); --inside interval with updated data
        t_update_ownership( null, new_id, a_vts, u_vte);

        dbms_output.put_line('new data inserted with id='|| new_id);
    END IF;
    END LOOP;
    CLOSE c_ids;
    commit;

END t_update_object;
--%%

CREATE OR REPLACE PROCEDURE t_update_ownership(
    owner_fk_p NUMBER,
    oid_fk_v NUMBER, --this is object_id of some object, NOT OID
    u_vts TIMESTAMP,
    u_vte TIMESTAMP) AS
    --variables
    a_vts TIMESTAMP;
    a_vte TIMESTAMP;
    op_type NUMBER;
    new_id NUMBER;
    id_val NUMBER;
    tbl_name VARCHAR(20);
    id_name VARCHAR(20);
    owner_fk_v NUMBER;
--cursor
    CURSOR c_ids IS SELECT ow.ownership_id
                    FROM ownership ow JOIN objects ob ON ow.oid_fk = ob.object_id
                    WHERE ob.oid
                              IN (    SELECT oid
                                      FROM objects
                                      WHERE object_id = oid_fk_v);
--exceptions
    INCORRECT_INTERVAL EXCEPTION;
BEGIN
    tbl_name := 'ownership';
    id_name := 'ownership_id';

    OPEN c_ids;
    LOOP
        FETCH c_ids into id_val;
        EXIT WHEN c_ids%notfound;
        dbms_output.put_line('Updating interval on record with id = '|| id_val);
        SELECT vfrom, vto INTO a_vts, a_vte FROM ownership WHERE ownership_id = id_val;
        dbms_output.put_line(a_vts || a_vte);
        SELECT COALESCE ( owner_fk_p, owner_fk) INTO owner_fk_v FROM ownership WHERE ownership_id = id_val; --if null use old value
        op_type := validinterval_type(a_vts, a_vte, u_vts, u_vte);
        dbms_output.put_line('operation type: ' || op_type);

        IF op_type = 1 then
            dbms_output.put_line('Update nothing, interval out of range');
        ELSIF op_type = 2 THEN --delete end of interval -----XXX + insert deleted interval as new with updated data
            update_vto(tbl_name, id_name, to_char(id_val), u_vts);
            insert_ownership(owner_fk_v, oid_fk_v, u_vts, a_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        ELSIF op_type = 3 THEN --delete inside -----XXXXX----- + insert deleted interval as new with updated data
            declare
                r_ownership ownership%ROWTYPE;
            begin
                update_vto(tbl_name, id_name, to_char(id_val), u_vts);
                --------- OBJECTS ----------
                SELECT * INTO r_ownership FROM ownership WHERE ownership_id = id_val;
                insert_ownership(r_ownership.owner_fk, r_ownership.oid_fk,  u_vte, a_vte);
                dbms_output.put_line('new data inserted with id='|| new_id);
                insert_ownership(owner_fk_v, oid_fk_v,  u_vts, u_vte);
                dbms_output.put_line('new data inserted with id='|| new_id);
            end;
        ELSIF op_type = 4 THEN -- update all XXXXX
            UPDATE ownership SET owner_fk = owner_fk_v, oid_fk = oid_fk_v WHERE ownership_id = id_val;
            dbms_output.put_line('updating whole data for object with id= '|| id_val);
        ELSIF op_type = 5 THEN -- update start of interval XXXX-----
            update_vfrom(tbl_name, id_name, to_char(id_val), u_vte);
            insert_ownership(owner_fk_v, oid_fk_v,  a_vts, u_vte);
            dbms_output.put_line('new data inserted with id='|| new_id);
        END IF;
    END LOOP;
    CLOSE c_ids;
    commit;
END t_update_ownership;
--%%
