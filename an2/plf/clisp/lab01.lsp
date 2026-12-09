(defun cmmdc (a b)
  (cond
    ((= b 0) a)
    (t (cmmdc b (mod a b)))
  )
)

(defun cmmmc2 (a b)
  (cond
    ((or (= a 0) (= b 0)) 0)
    (t (/ (* a b) (cmmdc a b)))
  )
)

(defun cmmmc (l)
  (cond
    ((null l) 1)
    ((numberp (car l)) (cmmmc2 (car l) (cmmmc (cdr l))))
    ((atom (car l)) (cmmmc (cdr l)))
    (t (cmmmc2 (cmmmc (car l)) (cmmmc (cdr l))))
  )
)





(defun munte_aux (l flag)
  (cond
    ((null (cdr l)) (= flag 2))
    ((and (= flag 0) (< (car l) (cadr l))) (munte_aux (cdr l) 1))
    ((and (= flag 1) (< (car l) (cadr l))) (munte_aux (cdr l) 1))
    ((and (= flag 1) (> (car l) (cadr l))) (munte_aux (cdr l) 2))
    ((and (= flag 2) (> (car l) (cadr l))) (munte_aux (cdr l) 2))
    (t nil)
  )
)

(defun munte (l)
  (cond
    ((null l) nil)
    ((null (cdr l)) nil)
    (t (munte_aux l 0))
  )
)





(defun maxim_lista (l)
  (cond
    ((numberp l) l)
    ((atom l) most-negative-fixnum)
    (t (apply #'max (mapcar #'maxim_lista l)))
  )
)

(defun elim_aux (l m)
  (cond
    ((and (numberp l) (= l m)) nil)
    ((atom l) (list l))
    (t (list (apply #'append
                    (mapcar #'(lambda (x) (elim_aux x m)) l))))
  )
)

(defun elimina_max (l)
  (cond
    ((null l) nil)
    (t (car (elim_aux l (maxim_lista l))))
  )
)





(defun produs_pari (l)
  (cond
    ((null l) 1)
    ((and (numberp (car l)) (= 0 (mod (car l) 2)))
     (* (car l) (produs_pari (cdr l))))
    ((atom (car l)) (produs_pari (cdr l)))
    (t (* (produs_pari (car l)) (produs_pari (cdr l))))
  )
)