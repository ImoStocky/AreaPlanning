ALTER SESSION SET NLS_DATE_FORMAT='YYYY-MM-DD';

drop table objects CASCADE CONSTRAINTS;
drop table pictures CASCADE CONSTRAINTS;
drop table ownership CASCADE CONSTRAINTS;
drop table owners CASCADE CONSTRAINTS;
drop sequence seq_oid;


-- Table with map objects, it is generalisation of all subclasses
-- created by merging enviroment, infrastructure, structures, territories, and properties
-- Identities of objects are assigned across many time intervals.
CREATE TABLE objects (
  object_pk NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  object    SDO_GEOMETRY,
  --oid for all map objects represents object across time -- surrogate key ?
  title     varchar(20),
  layer     varchar(20),
  type      varchar(20),
  oid       number not null,
  vfrom     TIMESTAMP not null,
  -- future() if opened interval,
  vto       TIMESTAMP not null
);

-- Table of entities who can own a property -- structure
create table owners (
  person_pk NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  name      varchar(100)
);

-- Relational table, describes validity in time and share
create table ownership (
  onwnership_pk  NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  person_fk      number,
  oid_fk         number,
  --vfrom part of FK
  vfrom          timestamp not null,
  vto            timestamp not null
);

-- Pictures of point of interests across time, assigned through OID
create TABLE pictures (
  picture_pk NUMBER GENERATED ALWAYS AS IDENTITY (START WITH 1 INCREMENT BY 1),
  photo    ORDSYS.ORDimage,
  photo_si ORDSYS.SI_StillImage,
  photo_ac ORDSYS.SI_AverageColor,
  photo_ch ORDSYS.SI_ColorHistogram,
  photo_pc ORDSYS.SI_PositionalColor,
  photo_tx ORDSYS.SI_Texture,

  title    VARCHAR(50),
  taken    TIMESTAMP,

  objects_fk number
);

--write constraints

--maps
-- nazvy tabulky a sloupce musi byt velkymi pismeny
DELETE FROM USER_SDO_GEOM_METADATA WHERE
  TABLE_NAME = 'OBJECTS' AND COLUMN_NAME = 'object';

INSERT INTO USER_SDO_GEOM_METADATA VALUES (
  'objects', 'object',
  -- souradnice X,Y s hodnotami 0-500 a presnosti 0.1 bod (velikost mrizky a hustota budu v planu z prikladu, napr. kulate rohy komunikace s presnosti 1 bod a stromy v zeleni s presnosti 0.1 bod)
  SDO_DIM_ARRAY(SDO_DIM_ELEMENT('X', 0, 500, 0.1), SDO_DIM_ELEMENT('Y', 0, 500, 0.1)),
  -- lokalni (negeograficky) souradnicovy system (v analytickych fcich neuvadet jednotky)
  NULL
);

COMMIT;