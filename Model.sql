ALTER SESSION SET NLS_DATE_FORMAT='YYYY-MM-DD';

drop table objects CASCADE CONSTRAINTS;
drop table images CASCADE CONSTRAINTS;
drop table ownership CASCADE CONSTRAINTS;
drop table owners CASCADE CONSTRAINTS;

-- Table with map objects, it is generalisation of all subclasses
-- created by merging enviroment, infrastructure, structures, territories, and properties
-- Identities of objects are assigned across many time intervals.
CREATE TABLE objects (
  object_id NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  shape    SDO_GEOMETRY,
  --oid for all map objects represents object across time -- surrogate key ?
  title     varchar(50),
  object_type      varchar(20),
  oid       number not null,
  vfrom     TIMESTAMP not null,
  -- future() if opened interval,
  vto       TIMESTAMP not null
);

-- Table of entities who can own a property -- structure
create table owners (
  owner_id NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  firstname      varchar(20),
  surname       varchar(20),
  address        varchar(50)
);

-- Relational table, describes validity in time and share
create table ownership (
  ownership_id  NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  owner_fk       number,
  oid_fk         number,
  --vfrom part of FK
  vfrom          timestamp not null,
  vto            timestamp not null
);

-- Pictures of point of interests across time, assigned through OID
create TABLE images (
  image_id NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  image    ORDSYS.ORDimage,
  image_si ORDSYS.SI_StillImage,
  image_ac ORDSYS.SI_AverageColor,
  image_ch ORDSYS.SI_ColorHistogram,
  image_pc ORDSYS.SI_PositionalColor,
  image_tx ORDSYS.SI_Texture,

  title    VARCHAR(50),
  taken    TIMESTAMP,

  object_fk number
);
/************ CONSTRAINTS ************/
-- OBJECTS
ALTER TABLE objects ADD CONSTRAINT PK_objects PRIMARY KEY (object_id);
ALTER TABLE objects ADD CONSTRAINT CHECK_entity_type CHECK ( object_type IN ('land','house','path','trees','water area','river') );
ALTER TABLE objects add constraint check(vfrom < vto); -- we need to check that one oid has non overlapping intervals!
alter table objects add constraint UK_objects_interval unique (oid, vfrom, vto);

-- OWNERS
ALTER TABLE owners ADD CONSTRAINT PK_owners PRIMARY KEY (owner_id);

-- IMAGES
ALTER TABLE images ADD CONSTRAINT PK_images PRIMARY KEY (image_id);
ALTER TABLE images ADD CONSTRAINT FK_images_objects FOREIGN KEY (object_fk) REFERENCES objects;

-- OWNERSHIP
ALTER TABLE ownership ADD CONSTRAINT PK_ownership PRIMARY KEY (ownership_id);
ALTER TABLE ownership ADD CONSTRAINT FK_ownership_owners FOREIGN KEY (owner_fk) REFERENCES owners;
ALTER TABLE ownership ADD CONSTRAINT FK_ownership_objects FOREIGN KEY (oid_fk) REFERENCES objects;
ALTER TABLE ownership add constraint check(vfrom < vto); -- we need to check that one oid has non overlapping intervals!
alter table ownership add constraint UK_ownership_interval unique (oid_fk, vfrom, vto);

/************ Spatial Reference System ************/
DELETE FROM user_sdo_geom_metadata WHERE
	TABLE_NAME = 'objects' AND COLUMN_NAME = 'shape';

INSERT INTO user_sdo_geom_metadata
    (TABLE_NAME,
     COLUMN_NAME,
     DIMINFO,
     SRID)
  VALUES (
  'objects',
  'shape',
  SDO_DIM_ARRAY(   -- 500X500 grid
    SDO_DIM_ELEMENT('X', 0, 500, 0.1),
    SDO_DIM_ELEMENT('Y', 0, 500, 0.1)
     ),
  NULL   -- SRID
);

/************ Spatial index ************/
CREATE INDEX objects_idx
   ON objects(shape)
   INDEXTYPE IS MDSYS.SPATIAL_INDEX_V2;


CREATE OR REPLACE FUNCTION future
    RETURN timestamp DETERMINISTIC
AS
BEGIN
    RETURN timestamp '9999-12-31 23:59:59';
END future;

CREATE OR REPLACE FUNCTION now
    RETURN timestamp
AS
BEGIN
    RETURN CURRENT_TIMESTAMP;
END now;

CREATE SEQUENCE seq_oid
    MINVALUE 1
    START WITH 1
    INCREMENT BY 1
    CACHE 10;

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

/*
CREATE OR REPLACE FUNCTION get_oid
    RETURN int
AS
BEGIN
    declare id int;
    select x from seq.oid returning x into;
    RETURN id;
END get_oid;

/************* INSERTS *****************/
/********* Insert owners ***************/
begin;
INSERT INTO owners (firstname, surname, address) VALUES('Michal', 'Burgh', 'Vodova 44-50, 612 00 Brno-Kr�lovo Pole');
INSERT INTO owners (firstname, surname, address) VALUES('Jan', 'Abib', 'Zem�d�lsk� 1686/30, 613 00 Brno-sever');
INSERT INTO owners (firstname, surname, address) VALUES('Marek', 'Somer', 'Plyn�rensk� 499/1, 602 00 Brno-st�ed');
INSERT INTO owners (firstname, surname, address) VALUES('Filip', 'Kin', '��psk� 1150/22, 627 00 Slatina');
INSERT INTO owners (firstname, surname, address) VALUES('Honza', 'Noprs', 'B�lorusk� 575/2, 625 00 Bohunice');
INSERT INTO owners (firstname, surname, address) VALUES('Peter', 'Tuvxy', 'Jemelkova 703/42, 625 00 Brno-Star� L�skovec');
INSERT INTO owners (firstname, surname, address) VALUES('Karel', 'Gott', 'Vintrovna 211/15, 664 41 Pop�vky');
INSERT INTO owners (firstname, surname, address) VALUES('Fiko', 'Pomecosipopit', 'Ostopovice 682, 664 49 Ostopovice');

INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(16.33,41.64, 26.40,41.64, 33.17,54.42, 33.69,55.40, 16.33,55.40, 16.33,41.64)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-05-04 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(71.04,39.97, 92.36,39.97, 91.39,52.74, 86.42,52.74, 71.04,39.97)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-05-04 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(126.78,39.59, 151.43,39.59, 160.70,44.08, 156.41,52.35, 142.16,52.35, 126.78,39.59)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-05-04 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(228.55,39.96, 253.20,39.96, 253.20,52.71, 243.91,52.71, 228.55,39.96)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-05-04 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(19.46,66.83, 36.82,66.83, 37.41,67.93, 44.11,80.59, 19.46,80.59, 19.46,66.83)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-11-10 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(154.49,82.91, 158.90,70.24, 167.66,70.24, 166.48,79.65, 162.55,82.91, 154.49,82.91)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-11-10 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(59.62,80.19, 52.91,67.53, 74.87,67.53, 59.62,80.19)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-11-10 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(85.68,69.64, 90.63,69.64, 89.66,82.30, 70.44,82.30, 85.68,69.64)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-11-10 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(197.40,69.59, 222.05,69.59, 206.80,82.26, 189.77,82.26, 190.00,75.74, 197.40,69.59)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1992-11-10 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(70.40,52.74, 47.21,52.75, 40.44,39.97, 55.02,39.97, 70.40,52.74)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-01-03 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(136.46,69.63, 146.06,69.63, 141.66,82.30, 121.21,82.30, 136.46,69.63)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-01-03 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(243.78,69.62, 253.18,69.62, 253.18,82.29, 228.53,82.29, 243.78,69.62)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-01-03 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(181.86,57.17, 182.06,51.34, 189.08,57.16, 181.86,57.17)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-01-03 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(181.34,71.49, 181.55,65.34, 188.74,65.34, 181.34,71.49)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-01-03 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(190.84,47.01, 191.08,40.07, 207.13,40.07, 222.49,52.83, 197.85,52.83, 190.84,47.01)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-03-11 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(109.46,82.30, 109.37,69.63, 124.98,69.63, 109.73,82.30, 109.46,82.30)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-03-11 08:00:00',
                                                                        future() );
INSERT INTO objects (shape, oid,  object_type, vfrom, vto) values (
                                                                        SDO_GEOMETRY(2003, NULL, NULL, SDO_ELEM_INFO_ARRAY(1, 1003, 1), SDO_ORDINATE_ARRAY(109.33,52.74, 109.23,39.97, 109.70,39.97, 125.08,52.73, 109.33,52.74)),
                                                                        seq_oid.nextval,
                                                                        'land',
                                                                        timestamp '1994-03-11 08:00:00',
                                                                        future() );

commit;

