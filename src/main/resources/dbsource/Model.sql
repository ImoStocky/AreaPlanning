ALTER SESSION SET NLS_DATE_FORMAT='YYYY-MM-DD';

drop table objects CASCADE CONSTRAINTS;
drop table images CASCADE CONSTRAINTS;
drop table ownership CASCADE CONSTRAINTS;
drop table owners CASCADE CONSTRAINTS;
DROP SEQUENCE seq_oid;
DROP INDEX objects_idx;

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
--/************ CONSTRAINTS ************/
-- OBJECTS
ALTER TABLE objects ADD CONSTRAINT PK_objects PRIMARY KEY (object_id);
ALTER TABLE objects ADD CONSTRAINT CHECK_entity_type CHECK ( object_type IN ('land','house','path','trees','water area','river') );
--ALTER TABLE objects add constraint check(vfrom < vto); -- we need to check that one oid has non overlapping intervals!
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
--ALTER TABLE ownership add constraint check(vfrom < vto); -- we need to check that one oid has non overlapping intervals!
alter table ownership add constraint UK_ownership_interval unique (oid_fk, vfrom, vto);

--/************ Spatial Reference System ************/
DELETE FROM user_sdo_geom_metadata WHERE
        TABLE_NAME = 'OBJECTS' AND COLUMN_NAME = 'SHAPE';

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

--/************ Spatial index ************/
CREATE INDEX objects_idx
    ON objects(shape)
    INDEXTYPE IS MDSYS.SPATIAL_INDEX_V2;


CREATE SEQUENCE seq_oid
    MINVALUE 1
    START WITH 1
    INCREMENT BY 1
    CACHE 10;
--%%

--/************* INSERTS *****************/
--/********* Insert owners ***************/

INSERT INTO owners (firstname, surname, address) VALUES('Michal', 'Burgh', 'Vodova 44-50, 612 00 Brno-Královo Pole');
INSERT INTO owners (firstname, surname, address) VALUES('Jan', 'Abib', 'Zemědělská 1686/30, 613 00 Brno-sever');
INSERT INTO owners (firstname, surname, address) VALUES('Marek', 'Somer', 'Plynárenská 499/1, 602 00 Brno-střed');
INSERT INTO owners (firstname, surname, address) VALUES('Filip', 'Kin', 'Pská 1150/22, 627 00 Slatina');
INSERT INTO owners (firstname, surname, address) VALUES('Honza', 'Noprs', 'Běloruská 575/2, 625 00 Bohunice');
INSERT INTO owners (firstname, surname, address) VALUES('Peter', 'Tuvxy', 'Jemelkova 703/42, 625 00 Brno-Starý Lískovec');
INSERT INTO owners (firstname, surname, address) VALUES('Karel', 'Gott', 'Vintrovna 211/15, 664 41 Popovky');
INSERT INTO owners (firstname, surname, address) VALUES('Fiko', 'Pomecosipopit', 'Ostopovice 682, 664 49 Ostopovice');

INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,4),SDO_ORDINATE_ARRAY(71.1242283656583,115.124228365658,50.8757716343417,115.124228365658,61,90.6821789367236)),
                                                                        'water area', 'Northern lake', 102, TO_TIMESTAMP('2000-11-30 22:48:05.483000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(223.6379,380.5135,243.1691,380.5135,244.7968,365.372,238.2863,365.372,237.9608,340.0263,261.7238,340.6847,263.3514,366.6886,254.8879,365.7011,254.5624,380.1843,278.9764,380.1843,279.302,330.1514,223.3124,328.8348,223.6379,380.5135)),
                                                                        'land', 'Park', 123, TO_TIMESTAMP('2004-12-01 09:03:14.047000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,4),SDO_ORDINATE_ARRAY(309.2788205961,463.2788205961,276.7211794039,463.2788205961,293,423.978271133557)),
                                                                        'water area', 'Southern lake', 121, TO_TIMESTAMP('2000-12-01 09:03:00.686000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(184.2499,477.2877,240.8905,477.946,239.2629,421.659,183.2733,421.0007,184.2499,477.2877)),
                                                                        'house', 'RedDoors', 122, TO_TIMESTAMP('2019-12-01 09:03:13.832644', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(154.953,357.8012,146.4895,346.6096,177.7395,321.264,186.5285,329.8223,154.953,357.8012)),
                                                                        'house', 'Church', 124, TO_TIMESTAMP('2019-12-01 09:03:14.262656', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(217.7785,302.5016,212.8957,296.5767,236.3332,269.5853,240.2395,275.8394,217.7785,302.5016)),
                                                                        'house', 'The spire', 125, TO_TIMESTAMP('2017-12-01 09:03:14.477000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(282.2316,278.8018,282.2316,242.923,303.716,242.2646,303.3905,277.8144,282.2316,278.8018)),
                                                                        'house', 'Barracks', 126, TO_TIMESTAMP('2017-12-01 09:03:14.687000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(161.1379,299.21,162.7655,282.7518,144.2108,282.4226,144.2108,300.5267,161.1379,299.21)),
                                                                        'house', 'Missile silo', 127, TO_TIMESTAMP('2017-12-01 09:03:14.902000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(132.4921,280.7768,132.8176,262.0145,112.3098,263.002,112.3098,283.4101,132.4921,280.7768)),
                                                                        'house', 'DUT Liberland', 128, TO_TIMESTAMP('2016-12-01 09:03:15.112000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(148.4426,259.052,163.091,260.6978,162.7655,243.9105,146.4895,241.9355,148.4426,259.052)),
                                                                        'house', 'Another one', 129, TO_TIMESTAMP('2015-12-01 09:03:15.325000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(237.9608,254.1145,236.3332,213.6274,224.2889,212.6399,223.3124,253.7854,237.9608,254.1145)),
                                                                        'house', 'Bar ktory neexistuje', 130, TO_TIMESTAMP('2015-12-01 09:03:15.533000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(187.1796,222.1856,186.5285,202.765,142.5832,202.4358,140.6301,220.5398,187.1796,222.1856)),
                                                                        'house', 'Naproti', 131, TO_TIMESTAMP('2015-12-01 09:03:15.753000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(122.0754,221.1982,122.0754,203.7525,103.1952,203.4233,96.3593,196.84,81.0598,197.4984,81.0598,223.1731,122.0754,221.1982)),
                                                                        'house', 'House 1', 132, TO_TIMESTAMP('2014-12-01 09:03:15.983000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(413.7421,251.1521,414.0676,236.0105,445.9686,237.9855,448.2473,226.1356,461.5936,227.4523,461.5936,234.3647,474.6145,236.0105,474.2889,248.1896,461.9191,247.8604,462.5702,263.9895,449.2238,262.6728,448.2473,251.8104,413.7421,251.1521)),
                                                                        'house', 'House 2', 133, TO_TIMESTAMP('2013-12-01 09:03:16.203000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(398.1171,218.0711,398.4426,201.9421,379.5624,201.2837,379.8879,181.2047,365.8905,181.2047,363.9374,220.0461,398.1171,218.0711)),
                                                                        'house', 'House 3', 134, TO_TIMESTAMP('2013-12-01 09:03:16.426000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(346.6848,198.3213,333.9895,187.4589,307.2968,209.842,324.8749,222.6794,346.6848,198.3213)),
                                                                        'house', 'House 4', 135, TO_TIMESTAMP('2010-12-01 09:03:16.658000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(383.4686,74.5556,383.7941,46.2475,366.216,46.2475,365.2395,73.5681,383.4686,74.5556)),
                                                                        'house', 'House 5', 136, TO_TIMESTAMP('2010-12-01 09:03:16.899000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(385.4218,37.3601,386.7238,11.3562,367.8436,10.6978,366.216,37.3601,385.4218,37.3601)),
                                                                        'house', 'House 6', 137, TO_TIMESTAMP('2010-12-01 09:03:17.114000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(349.2889,29.131,347.3358,52.8308,325.2004,52.8308,325.2004,28.4727,349.2889,29.131)),
                                                                        'house', 'typo', 138, TO_TIMESTAMP('2010-12-01 09:03:17.324000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(184.2499,106.4845,190.4348,86.7347,217.7785,73.5681,232.427,74.8848,232.1014,58.7558,214.8488,59.7433,198.8983,63.0349,182.6223,73.8973,169.6014,93.318,184.2499,106.4845)),
                                                                        'house', 'Hydro power c.o.', 139, TO_TIMESTAMP('2012-12-01 09:03:17.540000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2040-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(136.7238,500,139.6535,388.0843,244.1457,282.7518,252.6093,297.235,143.5598,388.0843,136.7238,500)),
                                                                        'river', 'Deimos', 140, TO_TIMESTAMP('2000-12-01 09:03:17.760000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(499.6796,458.1962,396.4895,451.2837,331.0598,386.1093,252.6093,297.235,244.1457,282.7518,245.7733,157.9987,208.0129,89.2034,157.2316,7.4062,169.927,6.4187,258.4686,145.655,261.7238,165.734,261.7238,279.9539,265.6301,294.108,336.5936,381.0072,385.7473,440.9151,402.0233,446.1817,499.6796,458.1962)),
                                                                        'river', 'Minerva', 141, TO_TIMESTAMP('2000-12-01 09:03:18.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(180.6691,477.946,177.7395,417.0507,241.8671,416.0632,186.203,366.6886,153.3254,391.3759,153.3254,477.2877,180.6691,477.946)),
                                                                        'land', 'Landia', 142, TO_TIMESTAMP('2004-12-01 09:03:18.244000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(330.7343,477.2877,376.9582,479.2627,375.6561,438.7755,307.6223,372.2844,267.2577,414.7465,329.1066,418.0382,330.7343,477.2877)),
                                                                        'land','Landia 2', 143, TO_TIMESTAMP('2004-12-01 09:03:18.451000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(325.2004,356.4845,302.7395,336.0764,310.552,328.8348,333.0129,346.6096,325.2004,356.4845)),
                                                                        'house', 'Hut 1', 144, TO_TIMESTAMP('2000-12-01 09:03:18.666000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2010-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(271.4895,281.4352,313.4816,280.7768,312.5051,301.5142,273.4426,300.5267,271.4895,281.4352)),
                                                                        'house', 'Hut 2', 145, TO_TIMESTAMP('2000-12-01 09:03:18.901000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2010-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(365.2395,79.8223,364.2629,99.5721,399.0936,100.2304,399.0936,5.7604,367.8436,3.7854,367.8436,8.7228,389.6535,9.7103,388.677,39.3351,365.8905,39.9934,365.8905,42.2976,389.6535,42.9559,387.7004,77.5181,365.2395,79.8223)),
                                                                        'land', 'Grasslands', 146, TO_TIMESTAMP('2003-12-01 09:03:19.141000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2003,null,null,SDO_ELEM_INFO_ARRAY(1,1003,1),SDO_ORDINATE_ARRAY(349.6145,24.5227,349.2889,7.7354,207.6874,7.4062,263.677,119.3219,273.4426,178.2423,352.5441,178.5714,352.5441,62.0474,319.341,62.0474,318.3645,20.2436,349.6145,24.5227)),
                                                                        'land', 'Fields of code', 147, TO_TIMESTAMP('2000-12-01 09:03:19.382000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2002,null,null,SDO_ELEM_INFO_ARRAY(1,2,1),SDO_ORDINATE_ARRAY(252.9348,497.6959,253.5858,410.7966)),
                                                                        'path', '21. jump street', 148, TO_TIMESTAMP('2010-12-01 09:03:19.614000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2002,null,null,SDO_ELEM_INFO_ARRAY(1,2,1),SDO_ORDINATE_ARRAY(253.5858,410.7966,138.3514,321.264,138.677,240.948)),
                                                                        'path', 'Grohova', 149, TO_TIMESTAMP('2005-12-01 09:03:19.841000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2002,null,null,SDO_ELEM_INFO_ARRAY(1,2,1),SDO_ORDINATE_ARRAY(7.4921,238.973,138.677,240.948,353.5207,231.4022,496.7499,225.4773)),
                                                                        'path', 'Semilaso', 150, TO_TIMESTAMP('2003-12-01 09:03:20.081000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2002,null,null,SDO_ELEM_INFO_ARRAY(1,2,1),SDO_ORDINATE_ARRAY(353.5207,294.2725,353.5207,231.4022)),
                                                                        'path', 'Berkova', 151, TO_TIMESTAMP('2005-12-01 09:03:20.334000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
INSERT INTO OBJECTS (SHAPE, OBJECT_TYPE, TITLE, OID, VFROM, VTO) VALUES(SDO_GEOMETRY(2002,null,null,SDO_ELEM_INFO_ARRAY(1,2,1),SDO_ORDINATE_ARRAY(253.5858,410.7966,353.5207,231.4022,356.4504,3.4562)),
                                                                        'path', 'Bozetechova', 152, TO_TIMESTAMP('2005-12-01 09:03:20.559000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));


insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Michal' and surname = 'Burgh'),
                                                                (select object_id from objects where title = 'Northern lake' ),
                                                                TO_TIMESTAMP('2000-11-30 22:48:05.483000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Jan' and surname = 'Abib'),
                                                                (select object_id from objects where title = 'Park' ),
                                                                TO_TIMESTAMP('2004-12-01 09:03:14.047000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'Southern lake' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:00.686000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Filip' and surname = 'Kin'),
                                                                (select object_id from objects where title = 'RedDoors' ),
                                                                TO_TIMESTAMP('2019-12-01 09:03:13.832644', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Honza' and surname = 'Noprs'),
                                                                (select object_id from objects where title = 'Church' ),
                                                                TO_TIMESTAMP('2019-12-01 09:03:14.262656', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Peter' and surname = 'Tuvxy'),
                                                                (select object_id from objects where title = 'The spire' ),
                                                                TO_TIMESTAMP('2017-12-01 09:03:14.477000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Karel' and surname = 'Gott'),
                                                                (select object_id from objects where title = 'Barracks' ),
                                                                TO_TIMESTAMP('2017-12-01 09:03:14.687000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Fiko' and surname = 'Pomecosipopit'),
                                                                (select object_id from objects where title = 'Missile silo' ),
                                                                TO_TIMESTAMP('2017-12-01 09:03:14.902000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Michal' and surname = 'Burgh'),
                                                                (select object_id from objects where title = 'DUT Liberland' ),
                                                                TO_TIMESTAMP('2016-12-01 09:03:15.112000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Jan' and surname = 'Abib'),
                                                                (select object_id from objects where title = 'Another one' ),
                                                                TO_TIMESTAMP('2015-12-01 09:03:15.325000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'Bar ktory neexistuje' ),
                                                                TO_TIMESTAMP('2015-12-01 09:03:15.533000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Filip' and surname = 'Kin'),
                                                                (select object_id from objects where title = 'Naproti' ),
                                                                TO_TIMESTAMP('2015-12-01 09:03:15.753000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Honza' and surname = 'Noprs'),
                                                                (select object_id from objects where title = 'House 1' ),
                                                                TO_TIMESTAMP('2014-12-01 09:03:15.983000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Peter' and surname = 'Tuvxy'),
                                                                (select object_id from objects where title = 'House 2' ),
                                                                TO_TIMESTAMP('2013-12-01 09:03:16.203000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Karel' and surname = 'Gott'),
                                                                (select object_id from objects where title = 'House 3' ),
                                                                TO_TIMESTAMP('2013-12-01 09:03:16.426000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Fiko' and surname = 'Pomecosipopit'),
                                                                (select object_id from objects where title = 'House 4' ),
                                                                TO_TIMESTAMP('2010-12-01 09:03:16.658000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Michal' and surname = 'Burgh'),
                                                                (select object_id from objects where title = 'House 5' ),
                                                                TO_TIMESTAMP('2010-12-01 09:03:16.899000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Jan' and surname = 'Abib'),
                                                                (select object_id from objects where title = 'House 6' ),
                                                                TO_TIMESTAMP('2010-12-01 09:03:17.114000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'typo' ),
                                                                TO_TIMESTAMP('2010-12-01 09:03:17.324000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Fiko' and surname = 'Pomecosipopit'),
                                                                (select object_id from objects where title = 'Hydro power c.o.' ),
                                                                TO_TIMESTAMP('2012-12-01 09:03:17.540000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2040-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Fiko' and surname = 'Pomecosipopit'),
                                                                (select object_id from objects where title = 'Deimos' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:17.760000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Fiko' and surname = 'Pomecosipopit'),
                                                                (select object_id from objects where title = 'Minerva' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:18.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Karel' and surname = 'Gott'),
                                                                (select object_id from objects where title = 'Landia' ),
                                                                TO_TIMESTAMP('2004-12-01 09:03:18.244000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Karel' and surname = 'Gott'),
                                                                (select object_id from objects where title = 'Landia 2' ),
                                                                TO_TIMESTAMP('2004-12-01 09:03:18.451000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Karel' and surname = 'Gott'),
                                                                (select object_id from objects where title = 'Hut 1' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:18.666000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2010-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Filip' and surname = 'Kin'),
                                                                (select object_id from objects where title = 'Hut 2' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:18.901000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('2010-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Filip' and surname = 'Kin'),
                                                                (select object_id from objects where title = 'Grasslands' ),
                                                                TO_TIMESTAMP('2003-12-01 09:03:19.141000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Filip' and surname = 'Kin'),
                                                                (select object_id from objects where title = 'Fields of code' ),
                                                                TO_TIMESTAMP('2000-12-01 09:03:19.382000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Honza' and surname = 'Noprs'),
                                                                (select object_id from objects where title = '21. jump street' ),
                                                                TO_TIMESTAMP('2010-12-01 09:03:19.614000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Honza' and surname = 'Noprs'),
                                                                (select object_id from objects where title = 'Grohova' ),
                                                                TO_TIMESTAMP('2005-12-01 09:03:19.841000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'Semilaso' ),
                                                                TO_TIMESTAMP('2003-12-01 09:03:20.081000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'Berkova' ),
                                                                TO_TIMESTAMP('2005-12-01 09:03:20.334000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
insert into OWNERSHIP (OWNER_FK, oid_fk, vfrom, vto) VALUES (
                                                                (select owner_id from owners where firstname =  'Marek' and surname = 'Somer'),
                                                                (select object_id from objects where title = 'Bozetechova' ),
                                                                TO_TIMESTAMP('2005-12-01 09:03:20.559000', 'YYYY-MM-DD HH24:MI:SS.FF6'), TO_TIMESTAMP('9999-12-31 23:59:59.000000', 'YYYY-MM-DD HH24:MI:SS.FF6'));
