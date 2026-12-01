grammar Config;

@header {
package configlang;
}

document
    : declaration* value EOF
    ;

declaration
    : NAME ':' value
    ;

value
    : NUMBER          # numberValue
    | STRING          # stringValue
    | dictionary      # dictionaryValue
    | '|' NAME '|'    # referenceValue
    ;

dictionary
    : '$[' (entry (',' entry)*)? ']'
    ;

entry
    : NAME ':' value
    ;

NUMBER : [0-9]+ '.' [0-9]* ;
STRING : '@"' ~["\r\n]* '"' ;
NAME   : [A-Z]+ ;
WS     : [ \t\r\n]+ -> skip ;
