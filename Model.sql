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
  surename       varchar(20),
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
  photo    ORDSYS.ORDimage,
  photo_si ORDSYS.SI_StillImage,
  photo_ac ORDSYS.SI_AverageColor,
  photo_ch ORDSYS.SI_ColorHistogram,
  photo_pc ORDSYS.SI_PositionalColor,
  photo_tx ORDSYS.SI_Texture,

  title    VARCHAR(50),
  taken    TIMESTAMP,

  object_fk number
);
/************ CONSTRAINTS ************/
-- OBJECTS
ALTER TABLE objects ADD CONSTRAINT PK_objects PRIMARY KEY (object_id);
ALTER TABLE objects ADD CONSTRAINT CHECK_entity_type CHECK ( object_type IN ('land','house','path','trees','water area','river') );

-- OWNERS
ALTER TABLE owners ADD CONSTRAINT PK_owners PRIMARY KEY (owner_id);

-- IMAGES
ALTER TABLE images ADD CONSTRAINT PK_images PRIMARY KEY (image_id);
ALTER TABLE images ADD CONSTRAINT FK_images_objects FOREIGN KEY (object_fk) REFERENCES objects;

-- OWNERSHIP
ALTER TABLE ownership ADD CONSTRAINT PK_ownership PRIMARY KEY (ownership_id);
ALTER TABLE ownership ADD CONSTRAINT FK_ownership_owners FOREIGN KEY (owner_fk) REFERENCES owners;
ALTER TABLE ownership ADD CONSTRAINT FK_ownership_objects FOREIGN KEY (oid_fk) REFERENCES objects;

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
